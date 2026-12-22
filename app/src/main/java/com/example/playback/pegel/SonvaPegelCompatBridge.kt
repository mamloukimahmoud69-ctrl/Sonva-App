package com.example.playback.pegel

/**
 * Coordinates Pegel [ChainPlan] updates from [AndroidEffectChain] to SONVA's in-pipeline PCM DSP
 * processor on Android 7.0–8.1 (API 24–27), where `DynamicsProcessing` (API 28+) does not exist.
 */
object SonvaPegelCompatBridge {
  @Volatile
  var onPlanUpdated: ((plan: ChainPlan?, enabled: Boolean) -> Unit)? = null

  @Volatile
  private var activeSessionId: Int? = null

  @Volatile
  private var activePlan: ChainPlan? = null

  @Volatile
  private var activeEnabled: Boolean = false

  @Synchronized
  fun apply(sessionId: Int, plan: ChainPlan, enabled: Boolean) {
    activeSessionId = sessionId
    activePlan = plan
    activeEnabled = enabled
    onPlanUpdated?.invoke(plan, enabled)
  }

  @Synchronized
  fun release(sessionId: Int) {
    if (activeSessionId == sessionId) {
      activeSessionId = null
      activePlan = null
      activeEnabled = false
      onPlanUpdated?.invoke(null, false)
    }
  }

  @Synchronized
  fun clear() {
    val hadState = activeSessionId != null || activePlan != null || activeEnabled
    activeSessionId = null
    activePlan = null
    activeEnabled = false
    if (hadState) {
      onPlanUpdated?.invoke(null, false)
    }
  }

  fun snapshot(): Triple<Int?, ChainPlan?, Boolean> =
    Triple(activeSessionId, activePlan, activeEnabled)
}
