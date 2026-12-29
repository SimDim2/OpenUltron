# Jarvis Android 0.3
Independent native client alongside OpenUltron. Requires a separate Jarvis Mobile v4 server on a trusted Tailscale network. Not compatible with the stock OpenUltron pairing endpoint. No server, personal configuration, APK or signing keys included.

Build locally using PowerShell from this directory. Run ./build.ps1 -Server laptop.example.ts.net:8443 -Tools C:\AndroidTools with your actual hostname. The private tools directory outside this repository must contain android-15 (build tools 35), android-35 (platform), jdk17.0.31_1, phone.p12 and its protected password file pass.txt. Keep these private. Output is build/Jarvis-Android.apk. Use a clean build directory. The APK embeds your server hostname.

## Voice sessions, version 0.4
Requires the owner-voice extension from jarvis-voice. Pair first and start the microphone from the visible app with notifications enabled. The direct button sounds a prompt. In wake mode say Jarvis alone, then wait for the prompt. After each beep the next utterance (up to 15 seconds of mono PCM at 16 kHz) goes to the paired laptop over HTTPS for speaker comparison and transcription. Anyone can trigger recording. Never assume that audio belongs to the owner or that voice matches prevent replay. The existing laptop profile is used. Old clients and text endpoints are not protected by speaker comparison.

The checkbox requests another prompt after a spoken answer even if the screen is off. When no speech is detected the service returns to on-device wake listening, or ends if unavailable. No offline language support means direct mode only. Android may interrupt the service. Stop via notification. Sensitive commands require review and no automatic payment is implemented.

## Integrations
* Gmail lists senders and subjects if the server already has permission. It does not read message bodies.
* Share selected text to Jarvis for a draft. Review both outgoing text and recipient. There is no automatic notification access.
* Save Markdown to an Obsidian vault with the Android document picker. There is no automatic vault indexing.
* Only calculator and Notepad can be requested on the PC after confirmation.
* Pending work: real device tests, camera and Halo transport, expanded Pilot actions, authenticated backup server and payment provider integration. No autonomous payments.

Run CommandsTest with Java assertions enabled. It tests parsing, not Android lifecycle, audio quality or device compatibility.

