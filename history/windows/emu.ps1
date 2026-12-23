$env:ANDROID_HOME='D:\android-sdk'
$env:ANDROID_AVD_HOME='D:\FlorisDev\avd'
$env:TEMP=$env:TMP='D:\FlorisDev\temp'
Start-Process -WindowStyle Hidden D:\android-sdk\emulator\emulator.exe -ArgumentList '-avd FlorisTest -no-window -no-snapshot -no-audio -gpu swiftshader_indirect -cores 2 -port 5580' -RedirectStandardOutput "$PWD\work\emu.log" -RedirectStandardError "$PWD\work\emu.err"
