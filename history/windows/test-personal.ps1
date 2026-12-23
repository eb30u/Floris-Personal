$lib=(Get-ChildItem D:\FlorisDev\gradle\wrapper -Recurse -Filter 'kotlin-compiler-embeddable-2.4.0.jar' | Select-Object -First 1).Directory.FullName
$src='outputs/FlorisPersonal/app/src/main/kotlin/dev/patrickgold/florisboard'
$cp="work/json.jar;$lib\kotlin-stdlib-2.4.0.jar;D:\android-sdk\platforms\android-37.0\android.jar"
java -cp "$lib\*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath $cp -d work/personal-tests.jar "$src/SpeechProfiles.kt" "$src/SpeechRequest.kt" work/Test.kt
if ($LASTEXITCODE -eq 0) {java -cp "work/personal-tests.jar;$cp" dev.patrickgold.florisboard.TestKt}
