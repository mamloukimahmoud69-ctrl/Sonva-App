package com.example.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.playback.pegel.BAND_CENTERS_HZ
import com.example.playback.pegel.BAND_COUNT
import com.example.playback.pegel.ChainPlan
import com.example.playback.pegel.LIMITER_THRESHOLD_DB
import com.example.playback.pegel.inputGainsDb
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * In-pipeline 64-bit floating-point [BaseAudioProcessor] implementing Pegel's full [ChainPlan]
 * on Android 7.0–8.1 (API 24–27), where platform `DynamicsProcessing` (API 28+) is unavailable:
 * - 10-band Peaking Equalizer at Pegel's exact [BAND_CENTERS_HZ] (`31.25 Hz..16 kHz`)
 * - Low-shelf Bass Booster at `plan.bassCutoffHz` with `plan.bassGainDb`
 * - Front headroom compensation (`-plan.headroomDb`)
 * - Stereo Balance (`leftGainDb` / `rightGainDb`)
 * - Loudness boost (`plan.loudnessGainDb`) pushed into a coupled `-0.5 dBFS` peak limiter + soft ceiling
 * - Mid-Side Stereo Virtualizer when `plan.virtualizerStrength != null` (used when HAL Virtualizer is unavailable)
 *
 * When disabled, null-planned (e.g. API 28+ where native `DynamicsProcessing` handles EQ/Bass/Loudness/Balance),
 * or set to an all-neutral flat plan, switches to bit-exact zero-overhead pass-through.
 */
@UnstableApi
class SonvaPegelCompatAudioProcessor : BaseAudioProcessor() {

  private companion object {
    const val MAX_CHANNELS = 8
    const val EQ_Q = 1.414
    const val BASS_SLOPE = 0.85
    const val ATTACK_TIME_SEC = 0.0004
    const val HOLD_TIME_SEC = 0.008
    const val RELEASE_TIME_SEC = 0.060
    const val SOFT_KNEE = 0.955
    const val HARD_CEILING = 0.999
    const val SOFT_HEADROOM = HARD_CEILING - SOFT_KNEE
    val LIMITER_THRESHOLD_LINEAR = 10.0.pow(LIMITER_THRESHOLD_DB / 20.0)
  }

  private class BiquadFilter {
    var active = false
    var b0 = 1.0
    var b1 = 0.0
    var b2 = 0.0
    var a1 = 0.0
    var a2 = 0.0

    val z1 = DoubleArray(MAX_CHANNELS)
    val z2 = DoubleArray(MAX_CHANNELS)

    fun resetState() {
      z1.fill(0.0)
      z2.fill(0.0)
    }

    fun setBypass() {
      active = false
      b0 = 1.0
      b1 = 0.0
      b2 = 0.0
      a1 = 0.0
      a2 = 0.0
    }

    fun setPeaking(freqHz: Double, q: Double, gainDb: Double, sampleRate: Double) {
      if (abs(gainDb) < 0.05) {
        setBypass()
        return
      }
      val safeFreq = freqHz.coerceIn(20.0, sampleRate * 0.45)
      val amp = 10.0.pow(gainDb / 40.0)
      val w0 = 2.0 * PI * safeFreq / sampleRate
      val cosW0 = cos(w0)
      val sinW0 = sin(w0)
      val alpha = sinW0 / (2.0 * q.coerceAtLeast(0.2))

      val nb0 = 1.0 + alpha * amp
      val nb1 = -2.0 * cosW0
      val nb2 = 1.0 - alpha * amp
      val na0 = 1.0 + alpha / amp
      val na1 = -2.0 * cosW0
      val na2 = 1.0 - alpha / amp

      val invA0 = 1.0 / na0
      b0 = nb0 * invA0
      b1 = nb1 * invA0
      b2 = nb2 * invA0
      a1 = na1 * invA0
      a2 = na2 * invA0
      active = true
    }

    fun setLowShelf(freqHz: Double, slope: Double, gainDb: Double, sampleRate: Double) {
      if (abs(gainDb) < 0.05) {
        setBypass()
        return
      }
      val safeFreq = freqHz.coerceIn(20.0, sampleRate * 0.45)
      val amp = 10.0.pow(gainDb / 40.0)
      val w0 = 2.0 * PI * safeFreq / sampleRate
      val cosW0 = cos(w0)
      val sinW0 = sin(w0)
      val inner = ((amp + 1.0 / amp) * (1.0 / slope.coerceIn(0.25, 2.0) - 1.0) + 2.0).coerceAtLeast(0.0001)
      val alpha = sinW0 * 0.5 * sqrt(inner)
      val twoSqrtAAlpha = 2.0 * sqrt(amp) * alpha

      val nb0 = amp * ((amp + 1.0) - (amp - 1.0) * cosW0 + twoSqrtAAlpha)
      val nb1 = 2.0 * amp * ((amp - 1.0) - (amp + 1.0) * cosW0)
      val nb2 = amp * ((amp + 1.0) - (amp - 1.0) * cosW0 - twoSqrtAAlpha)
      val na0 = (amp + 1.0) + (amp - 1.0) * cosW0 + twoSqrtAAlpha
      val na1 = -2.0 * ((amp - 1.0) + (amp + 1.0) * cosW0)
      val na2 = (amp + 1.0) + (amp - 1.0) * cosW0 - twoSqrtAAlpha

      val invA0 = 1.0 / na0
      b0 = nb0 * invA0
      b1 = nb1 * invA0
      b2 = nb2 * invA0
      a1 = na1 * invA0
      a2 = na2 * invA0
      active = true
    }

    fun process(sample: Double, ch: Int): Double {
      if (!active) return sample
      val out = b0 * sample + z1[ch]
      z1[ch] = b1 * sample - a1 * out + z2[ch]
      z2[ch] = b2 * sample - a2 * out
      return out
    }
  }

  @Volatile private var pendingPlan: ChainPlan? = null
  @Volatile private var pendingEnabled: Boolean = false
  @Volatile private var planVersion: Long = 1L

  private var appliedVersion: Long = -1L
  private var appliedSampleRateHz: Int = -1
  private var sampleRateHz: Int = 44100
  private var channelCount: Int = 2
  private var encoding: Int = C.ENCODING_PCM_16BIT

  private val eqFilters = Array(BAND_COUNT) { BiquadFilter() }
  private val bassFilter = BiquadFilter()

  private var processingActive = false
  private var leftInputGain = 1.0
  private var rightInputGain = 1.0
  private var stereoWidth = 1.0
  private var limiterEnabled = false

  private var limiterEnv = 1.0
  private var holdRemainingSamples = 0
  private var attackAlpha = 1.0
  private var releaseAlpha = 1.0
  private var holdDurationSamples = 353

  private val frameWorkBuffer = DoubleArray(MAX_CHANNELS)

  fun updatePlan(plan: ChainPlan?, enabled: Boolean) {
    pendingPlan = plan
    pendingEnabled = enabled
    planVersion++
  }

  override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
    val enc = inputAudioFormat.encoding
    if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
      return AudioFormat.NOT_SET
    }
    if (inputAudioFormat.channelCount !in 1..MAX_CHANNELS) {
      return AudioFormat.NOT_SET
    }
    sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8000)
    channelCount = inputAudioFormat.channelCount
    encoding = enc
    recomputeLimiterTimeConstants()
    resetFilterAndLimiterStates()
    appliedSampleRateHz = -1
    return inputAudioFormat
  }

  override fun queueInput(inputBuffer: ByteBuffer) {
    val remaining = inputBuffer.remaining()
    if (remaining == 0) return

    syncCoefficientsIfNeeded()

    if (!processingActive) {
      if (inputBuffer.order() == ByteOrder.nativeOrder()) {
        val outBuffer = replaceOutputBuffer(remaining)
        outBuffer.put(inputBuffer)
        outBuffer.flip()
      } else {
        val readView = inputBuffer.asReadOnlyBuffer().order(inputBuffer.order())
        val outBuffer = replaceOutputBuffer(remaining)
        if (outBuffer.order() != ByteOrder.nativeOrder()) {
          outBuffer.order(ByteOrder.nativeOrder())
        }
        copyOrderNormalized(readView, outBuffer)
        inputBuffer.position(inputBuffer.limit())
        outBuffer.flip()
      }
      return
    }

    val readView = inputBuffer.asReadOnlyBuffer().order(inputBuffer.order())
    val outBuffer = replaceOutputBuffer(remaining)
    if (outBuffer.order() != ByteOrder.nativeOrder()) {
      outBuffer.order(ByteOrder.nativeOrder())
    }
    processPcmBuffer(readView, outBuffer)
    inputBuffer.position(inputBuffer.limit())
    outBuffer.flip()
  }

  internal fun processInterleavedFloatForTest(
    samples: FloatArray,
    sampleRate: Int,
    channels: Int,
  ) {
    sampleRateHz = sampleRate.coerceAtLeast(8000)
    channelCount = channels.coerceIn(1, MAX_CHANNELS)
    recomputeLimiterTimeConstants()
    syncCoefficientsIfNeeded()
    if (!processingActive) return

    val totalFrames = samples.size / channelCount
    var idx = 0
    for (f in 0 until totalFrames) {
      for (ch in 0 until channelCount) {
        val raw = samples[idx + ch].toDouble()
        frameWorkBuffer[ch] = if (raw.isFinite()) raw else 0.0
      }
      processFrameInPlace(channelCount)
      for (ch in 0 until channelCount) {
        samples[idx + ch] = frameWorkBuffer[ch].toFloat().coerceIn(-1f, 1f)
      }
      idx += channelCount
    }
  }

  override fun onFlush() {
    resetFilterAndLimiterStates()
  }

  override fun onReset() {
    resetFilterAndLimiterStates()
    appliedSampleRateHz = -1
  }

  private fun recomputeLimiterTimeConstants() {
    val sr = sampleRateHz.toDouble()
    attackAlpha = 1.0 - exp(-1.0 / (ATTACK_TIME_SEC * sr))
    releaseAlpha = 1.0 - exp(-1.0 / (RELEASE_TIME_SEC * sr))
    holdDurationSamples = max(1, (HOLD_TIME_SEC * sr).roundToInt())
  }

  private fun resetFilterAndLimiterStates() {
    for (filter in eqFilters) filter.resetState()
    bassFilter.resetState()
    limiterEnv = 1.0
    holdRemainingSamples = 0
  }

  private fun syncCoefficientsIfNeeded() {
    val targetVer = planVersion
    if (appliedVersion == targetVer && appliedSampleRateHz == sampleRateHz) return
    appliedVersion = targetVer
    appliedSampleRateHz = sampleRateHz

    val plan = pendingPlan
    if (!pendingEnabled || plan == null) {
      processingActive = false
      return
    }

    val sr = sampleRateHz.toDouble()
    var anyEffect = false

    for (i in 0 until BAND_COUNT) {
      val db = plan.postEqGainsDb.getOrElse(i) { 0f }.toDouble()
      eqFilters[i].setPeaking(BAND_CENTERS_HZ[i].toDouble(), EQ_Q, db, sr)
      if (eqFilters[i].active) anyEffect = true
    }

    val bassDb = plan.bassGainDb.toDouble()
    if (bassDb > 0.05) {
      bassFilter.setLowShelf(plan.bassCutoffHz.toDouble().coerceAtLeast(20.0), BASS_SLOPE, bassDb, sr)
      if (bassFilter.active) anyEffect = true
    } else {
      bassFilter.setBypass()
    }

    val (leftDb, rightDb) = inputGainsDb(plan)
    leftInputGain = 10.0.pow(leftDb / 20.0)
    rightInputGain = 10.0.pow(rightDb / 20.0)
    if (abs(leftDb) >= 0.05f || abs(rightDb) >= 0.05f) {
      anyEffect = true
    }

    val virtStrength = (plan.virtualizerStrength ?: 0).coerceIn(0, 1000)
    stereoWidth = if (virtStrength > 0) {
      anyEffect = true
      1.0 + (virtStrength / 1000.0) * 0.75
    } else {
      1.0
    }

    limiterEnabled = anyEffect
    processingActive = anyEffect
  }

  private fun copyOrderNormalized(inBuf: ByteBuffer, outBuf: ByteBuffer) {
    when (encoding) {
      C.ENCODING_PCM_16BIT -> {
        while (inBuf.remaining() >= 2 && outBuf.remaining() >= 2) {
          outBuf.putShort(inBuf.short)
        }
      }
      C.ENCODING_PCM_FLOAT -> {
        while (inBuf.remaining() >= 4 && outBuf.remaining() >= 4) {
          outBuf.putFloat(inBuf.float)
        }
      }
    }
    while (inBuf.hasRemaining() && outBuf.hasRemaining()) {
      outBuf.put(inBuf.get())
    }
  }

  private fun processPcmBuffer(inBuf: ByteBuffer, outBuf: ByteBuffer) {
    val chCount = channelCount
    when (encoding) {
      C.ENCODING_PCM_16BIT -> {
        val totalFrames = inBuf.remaining() / (chCount * 2)
        for (f in 0 until totalFrames) {
          for (ch in 0 until chCount) {
            frameWorkBuffer[ch] = inBuf.short.toDouble() / 32768.0
          }
          processFrameInPlace(chCount)
          for (ch in 0 until chCount) {
            val s = frameWorkBuffer[ch]
            val q = if (s >= 0.0) {
              (s * 32767.0).roundToInt().coerceIn(0, 32767)
            } else {
              (s * 32768.0).roundToInt().coerceIn(-32768, 0)
            }
            outBuf.putShort(q.toShort())
          }
        }
      }
      C.ENCODING_PCM_FLOAT -> {
        val totalFrames = inBuf.remaining() / (chCount * 4)
        for (f in 0 until totalFrames) {
          for (ch in 0 until chCount) {
            val raw = inBuf.float.toDouble()
            frameWorkBuffer[ch] = if (raw.isFinite()) raw else 0.0
          }
          processFrameInPlace(chCount)
          for (ch in 0 until chCount) {
            outBuf.putFloat(frameWorkBuffer[ch].toFloat().coerceIn(-1f, 1f))
          }
        }
      }
    }
    while (inBuf.hasRemaining() && outBuf.hasRemaining()) {
      outBuf.put(inBuf.get())
    }
  }

  private fun processFrameInPlace(chCount: Int) {
    for (ch in 0 until chCount) {
      val inGain = when {
        chCount == 1 -> (leftInputGain + rightInputGain) * 0.5
        ch == 0 -> leftInputGain
        ch == 1 -> rightInputGain
        else -> (leftInputGain + rightInputGain) * 0.5
      }
      var s = frameWorkBuffer[ch] * inGain

      // 1. Low-shelf Bass Booster (pre-EQ, mirroring DynamicsProcessing preEQ stage)
      if (bassFilter.active) {
        s = bassFilter.process(s, ch)
      }

      // 2. 10-band Peaking Equalizer at Pegel's exact BAND_CENTERS_HZ
      for (b in 0 until BAND_COUNT) {
        val filter = eqFilters[b]
        if (filter.active) {
          s = filter.process(s, ch)
        }
      }

      frameWorkBuffer[ch] = s
    }

    // 3. Stereo Mid-Side Virtualizer width (used when HAL Virtualizer is unavailable)
    if (chCount == 2 && stereoWidth != 1.0) {
      val l = frameWorkBuffer[0]
      val r = frameWorkBuffer[1]
      val mid = 0.5 * (l + r)
      val side = 0.5 * (l - r) * stereoWidth
      frameWorkBuffer[0] = mid + side
      frameWorkBuffer[1] = mid - side
    }

    // 4. Coupled feedforward peak-hold limiter (-0.5 dBFS threshold) + C1 soft ceiling
    if (limiterEnabled) {
      var peak = 0.0
      for (ch in 0 until chCount) {
        val a = abs(frameWorkBuffer[ch])
        if (a > peak) peak = a
      }
      val requiredGain = if (peak > LIMITER_THRESHOLD_LINEAR) {
        LIMITER_THRESHOLD_LINEAR / peak
      } else {
        1.0
      }
      if (requiredGain < limiterEnv) {
        limiterEnv += attackAlpha * (requiredGain - limiterEnv)
        holdRemainingSamples = holdDurationSamples
      } else if (holdRemainingSamples > 0) {
        holdRemainingSamples--
      } else if (requiredGain > limiterEnv) {
        limiterEnv += releaseAlpha * (requiredGain - limiterEnv)
        if (limiterEnv > 0.999999 && requiredGain == 1.0) {
          limiterEnv = 1.0
        }
      }
      val env = limiterEnv
      for (ch in 0 until chCount) {
        frameWorkBuffer[ch] = applySoftCeiling(frameWorkBuffer[ch] * env)
      }
    }
  }

  private fun applySoftCeiling(x: Double): Double {
    val absX = abs(x)
    if (absX <= SOFT_KNEE) return x
    val limited = SOFT_KNEE + SOFT_HEADROOM * tanh((absX - SOFT_KNEE) / SOFT_HEADROOM)
    return if (x >= 0.0) limited else -limited
  }
}
