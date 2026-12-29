param([Parameter(Mandatory)][string]$Server,[Parameter(Mandatory)][string]$Tools)
$ErrorActionPreference='Stop'
if($Server -cnotmatch '^[a-z0-9-]+[.][a-z0-9-]+[.]ts[.]net:8443$'){throw 'Expected Tailscale host with port 8443'}
$root=(Resolve-Path $Tools).Path
$b="$root/android-15"
$j="$root/jdk17.0.21_1/bin"
$a="$root/android-35/android.jar"
New-Item -ItemType Directory -Force "$PSScriptRoot/build" | Out-Null
Push-Location "$PSScriptRoot/build"
try {
[IO.File]::WriteAllText("$PWD/Endpoint.java",'package bg.simeon.jarvis; final class Endpoint {static final String host="'+$Server+'";}')
function Invoke-BuildTool($executable){ & $executable @args; if($LASTEXITCODE){throw $executable} }
New-Item -ItemType Directory -Force classes | Out-Null
Invoke-BuildTool "$j/javac.exe" -encoding UTF-8 --release 8 -classpath $a -d classes ../Main.java ../ConnectionCheck.java ../Commands.java ../Wake.java ../VoiceService.java Endpoint.java
Invoke-BuildTool "$j/jar.exe" cf code.jar -C classes .
Invoke-BuildTool "$j/java.exe" -cp "$b/lib/d8.jar" com.android.tools.r8.D8 --min-api 31 --lib $a code.jar
Invoke-BuildTool "$b/aapt2.exe" link -I $a --manifest ../AndroidManifest.xml -o base.apk
Invoke-BuildTool "$b/aapt.exe" add base.apk classes.dex
Invoke-BuildTool "$b/zipalign.exe" -f 4 base.apk aligned.apk
Invoke-BuildTool "$j/java.exe" -jar "$b/lib/apksigner.jar" sign --ks "$root/phone.p12" --ks-pass "file:$root/pass.txt" --out Jarvis-Android.apk aligned.apk
Invoke-BuildTool "$j/java.exe" -jar "$b/lib/apksigner.jar" verify Jarvis-Android.apk
Invoke-BuildTool "$b/aapt.exe" dump permissions Jarvis-Android.apk




} finally {Pop-Location}

