# SONVA Privacy Policy

**Effective Date:** [INSERT EFFECTIVE DATE BEFORE PUBLICATION]  
**App Name:** SONVA  
**Package ID:** `com.sonva.player`  
**Hosted Privacy Policy URL:** [INSERT HOSTED PRIVACY POLICY URL BEFORE GOOGLE PLAY SUBMISSION]  
**Contact:** [INSERT DEVELOPER OR PUBLISHER CONTACT EMAIL]

---

## 1. Summary

SONVA is an offline-first audio and video player for Android. You can play your local audio and video files, customize sound profiles, view embedded or local lyrics, and lock private videos in the Hidden Vault without creating an account or signing in.

SONVA does **not** include advertising SDKs, third-party analytics SDKs, crash-reporting trackers, or user accounts. Most processing stays exclusively on your device. However, when you **explicitly initiate** optional online features (such as searching online lyrics or opening external web search/translation links), limited track metadata or lyrics text is transmitted over HTTPS to external services as described below.

---

## 2. Information Processed Locally on Your Device

SONVA stores and processes the following data locally on your device to provide core playback and personalization features:

- **Local Media Library & Metadata:** File names, track titles, artists, albums, durations, artwork, and folder paths from Android MediaStore or files you open from file managers and messaging apps.
- **Playback State & Preferences:** Active queue items, playback position, repeat/shuffle settings, theme/accent/language choices, custom playlists, and equalizer/audio profiles.
- **Aura & Echo On-Device Learning (Optional):** If enabled, SONVA learns your local listening patterns, equalizer usage, and notification preferences strictly on-device (`sonva_aura.db` and `sonva_echo_adaptive_v1`). You can disable or clear Aura data in Settings. Hidden Vault playback and items are strictly excluded from Aura and Echo tracking.
- **Hidden Vault Security Data:** If you set up the Hidden Vault, SONVA stores a cryptographic PIN verifier encrypted using `AndroidKeyStore`, lockout attempt counters, optional biometric-unlock toggle preference, and metadata identifying which videos belong to the Hidden Vault. Biometric verification is handled by the Android system (`BiometricPrompt`); SONVA never reads or stores raw biometric data.
- **Saved Clips & Custom Visuals:** Audio clips you trim and save, profile avatars, and custom background images you choose from your device.

---

## 3. External Network Transmissions & Third-Party Services

### A. Optional Online Lyrics Lookup (`lrclib.net`)
- Automatic playback and initial lyrics opening operate **offline only** (checking custom user-edited lyrics, local `.lrc`/`.txt`/`.srt` files, MediaStore lyric files, and embedded audio tags).
- **Only when you explicitly tap an online lyrics search action** (e.g., "Search Online Lyrics"), SONVA sends an HTTPS `GET` request directly to **`https://lrclib.net/api/search`** containing:
  - **`track_name`**: Cleaned track title.
  - **`artist_name`** *(optional)*: Cleaned artist name (omitted if empty or unknown).
  - **`User-Agent`**: `SonvaAndroid/1.0`.
  - **Standard HTTPS transport metadata**: Your device's IP address and standard network headers received by the remote server to complete the request.
- SONVA does **not** send device IDs, account identifiers, audio files, playback history, or Hidden Vault data to `lrclib.net`.

### B. User-Initiated External Browser / App Links
From the Lyrics screen menu or fallback actions, if you explicitly tap one of these options, SONVA opens an external web URL (`Intent.ACTION_VIEW`) in your browser or target app:
- **Google Translate (`https://translate.google.com/`):** Sends up to 1,800 characters of the currently displayed lyrics text (or the track title and artist if no lyrics are loaded) along with the target language (`ar` or `en`).
- **Google Search (`https://www.google.com/search`):** Sends the track title, artist name, and `"lyrics"`.
- **Genius Search (`https://genius.com/search`):** Sends the track title and artist name.

Data sent to `lrclib.net`, Google, or Genius is governed by those respective third-party services' privacy policies once requested or opened by you.

### C. System Share Sheets
If you explicitly choose to share an audio track, video, trimmed clip, equalizer profile JSON, or APK installer file, SONVA passes that item to Android's system share chooser so **you** decide which app or recipient receives it.

---

## 4. Android Permissions Used by SONVA

SONVA requests only the permissions required for its features:

- **Audio & Video Access (`READ_MEDIA_AUDIO`, `READ_MEDIA_VIDEO`, `READ_MEDIA_VISUAL_USER_SELECTED`, and `READ_EXTERNAL_STORAGE` on Android 12 and lower):** Scans and plays local music and video files, and supports partial media selection on Android 14+.
- **Legacy Storage Write (`WRITE_EXTERNAL_STORAGE` on Android 9 / API 28 and lower only):** Saves trimmed audio clips or ringtones to public device storage on older Android versions.
- **Audio Effects (`MODIFY_AUDIO_SETTINGS`):** Applies Equalizer, Bass Boost, Reverb, and audio loudness effects. *(SONVA does **not** request microphone access / `RECORD_AUDIO`; the live spectrum visualizer reads internal playback PCM buffers directly.)*
- **Foreground Playback & Wake Lock (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`):** Keeps audio and non-vault video playback running reliably in the background.
- **Notifications (`POST_NOTIFICATIONS` on Android 13+):** Displays playback controls and optional new-audio notifications.
- **Internet Access (`INTERNET`):** Used strictly for explicit user-requested online lyrics searches against `https://lrclib.net/api/search` over HTTPS.
- **System Settings Write (`WRITE_SETTINGS`, optional special permission):** Granted only if you explicitly assign a trimmed clip as your device ringtone, notification sound, or alarm tone.

---

## 5. Backups, Data Retention & Deletion

- **Excluded from Cloud Backup & Device Transfer:** To protect your privacy and device-bound security keys, SONVA excludes Hidden Vault PIN envelopes, Hidden Vault video metadata, Aura behavioral history (`sonva_aura.db`), Echo adaptive counters (`sonva_echo_adaptive_v1`), local playback queue/history (`media_prefs`), local media caches, and WorkManager state from Android Auto Backup and Android 12+ Device-to-Device transfer.
- **Safe Non-Sensitive Restore:** Non-sensitive audio equalizer profiles/presets (`sonva_pegel.db`), notification language preference, and non-sensitive visual customization files may be included in Android's encrypted device backup.
- **Your Control & Deletion:** You can clear cached thumbnails/metadata, disable or reset Aura data, clear custom lyrics, or remove Hidden Vault entries directly in SONVA, or delete all app data by clearing app storage or uninstalling SONVA from your device.

---

## 6. Children's Privacy

SONVA does not knowingly collect personal information from children and does not operate user accounts or remote tracking servers.

---

## 7. Changes & Contact

We may update this Privacy Policy as SONVA evolves. Any updates will be posted at the hosted Privacy Policy URL listed above with an updated effective date.

For privacy questions or requests, contact: **[INSERT DEVELOPER OR PUBLISHER CONTACT EMAIL]**
