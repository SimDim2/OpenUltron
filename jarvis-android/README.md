# Jarvis Android 0.2
Independent native client alongside OpenUltron. Requires a separate Jarvis Mobile v4 server on a trusted Tailscale network. Not compatible with the stock OpenUltron pairing endpoint. No server, personal configuration, APK or signing keys included.

Build locally using PowerShell from this directory. Run ./build.ps1 -Server laptop.example.ts.net:8443 -Tools C:\AndroidTools with your actual hostname. The private tools directory outside this repository must contain android-15 (build tools 35), android-35 (platform), jdk17.0.21_1, phone.p12 and its protected password file pass.txt. Keep these private. Output is build/Jarvis-Android.apk. Use a clean build directory. The APK embeds your server hostname.

Speech recognition uses Android and may involve the configured recognition provider. The user explicitly starts listening. The app drops its pairing token on process exit. Typed or recognized questions outside the local command list go to the server. Do not enter financial credentials. Contacts use a single-entry picker. Viber, SMS and email drafts require user review in other apps. Payment preview is local and only opens Revolut. No transfer or financial account access. No accessibility control, background listening or HALO in this module.

The prior build received an unresolved AVG suspicious-app warning. Do not override warnings. This build requires device testing and independent review before use.
