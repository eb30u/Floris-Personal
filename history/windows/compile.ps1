$lib=(Get-ChildItem D:\FlorisDev\gradle\wrapper -Recurse -Filter 'kotlin-compiler-embeddable*.jar' | Select-Object -First 1).Directory.FullName
$src='outputs/FlorisBoard/app/src/main/kotlin/dev/patrickgold/florisboard'
$cp="work/json.jar;$lib\kotlin-stdlib-2.4.0.jar;D:\android-sdk\platforms\android-37.0\android.jar"
$cp+=";$lib\kotlinx-coroutines-core-jvm-1.10.2.jar"
$files=(Get-ChildItem "$src/Speech*.kt").FullName
java -cp "$lib\*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -classpath $cp -d work/check.jar $files work/Stub.kt work/Scope.kt
