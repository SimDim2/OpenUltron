# Jarvis Android 0.3
Independent native client alongside OpenUltron. Requires a separate Jarvis Mobile v4 server on a trusted Tailscale network. Not compatible with the stock OpenUltron pairing endpoint. No server, personal configuration, APK or signing keys included.

Build locally using PowerShell from this directory. Run ./build.ps1 -Server laptop.example.ts.net:8443 -Tools C:\AndroidTools with your actual hostname. The private tools directory outside this repository must contain android-15 (build tools 35), android-35 (platform), jdk17.0.31_1, phone.p12 and its protected password file pass.txt. Keep these private. Output is build/Jarvis-Android.apk. Use a clean build directory. The APK embeds your server hostname.

Speech recognition uses Android and may involve the configured recognition provider. The user explicitly starts listening. The app drops its pairing token on process exit. Typed or recognized questions outside the local command list go to the server. Do not enter financial credentials. Contacts use a single-entry picker. Viber, SMS and email drafts require user review in other apps. Payment preview is local and only opens Revolut. No transfer or financial account access. No accessibility control or HALO in this module.

The prior build received an unresolved AVG suspicious-app warning. Do not override warnings. This build requires device testing and independent review before use.

## Experimental voice session
Start from the visible app after pairing. Microphone and visible notification required. Only the on-device recognizer is used in the foreground service. Say “Джарвис” followed by a question in one phrase or the next recognition result within eight seconds. Anyone nearby can trigger it. Recognized questions go to the server and answers play aloud. This is repeated speech recognition with gaps and battery costs. It is not a dedicated wake-word detector. Availability depends on Bulgarian offline support and device power management. Stop with the notification or “Джарвис, спри”. No automatic start at boot.

## Integrations
* Gmail lists senders and subjects if the server already has permission. It does not read message bodies.
* Share selected text to Jarvis for a draft. Review both outgoing text and recipient. There is no automatic notification access.
* Save Markdown to an Obsidian vault with the Android document picker. There is no automatic vault indexing.
* Only calculator and Notepad can be requested on the PC after confirmation.
* Pending work: real device tests, camera and Halo transport, expanded Pilot actions, authenticated backup server and payment provider integration. No autonomous payments.

Run CommandsTest with Java assertions enabled. It tests parsing, not Android lifecycle, audio quality or device compatibility.
