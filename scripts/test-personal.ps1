$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$cache = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $HOME '.gradle' }
$compiler = Get-ChildItem "$cache\wrapper" -Recurse -Filter 'kotlin-compiler-embeddable-*.jar' |
    Where-Object { $_.FullName -match 'gradle-9\.2\.0[\\/]lib' } | Select-Object -First 1
if (!$compiler) { throw 'Run gradlew.bat --version first' }
$lib = $compiler.Directory.FullName
$stdlib = (Get-ChildItem $lib -Filter 'kotlin-stdlib-*.jar' | Select-Object -First 1).FullName
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
$android = "$sdk\platforms\android-36\android.jar"
if (!(Test-Path $android)) { throw 'Install Android SDK platform 36' }
$build = New-Item -ItemType Directory -Force -Path "$root\build\speech-tests"
$json = "$build\json.jar"
if (!(Test-Path $json)) {
    Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/json/json/20250517/json-20250517.jar' -OutFile $json
}
if ((Get-FileHash $json).Hash -ne '3EA61B2A06E31EDF1C91134FE9106B0EBB16628BE169F3DB75BC7A2B06B45796') { throw 'Unexpected org.json digest' }
$src = "$root\app\src\main\kotlin\dev\patrickgold\florisboard"
$cp = "$json;$stdlib;$android"
java -cp "$lib\*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath $cp -d "$build\tests.jar" "$src\SpeechProfiles.kt" "$src\SpeechRequest.kt" "$PSScriptRoot\Test.kt"
if ($LASTEXITCODE) { exit $LASTEXITCODE }
java -cp "$build\tests.jar;$cp" dev.patrickgold.florisboard.TestKt
exit $LASTEXITCODE
