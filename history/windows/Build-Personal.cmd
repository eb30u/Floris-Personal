@echo off
setlocal
cd /d "%~dp0FlorisPersonal"
set "GRADLE_USER_HOME=D:\FlorisDev\gradle"
set "TEMP=D:\FlorisDev\temp"
set "TMP=%TEMP%"
set "ANDROID_HOME=D:\android-sdk"
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
set "CARGO_HOME=D:\FlorisDev\cargo"
set "PATH=%USERPROFILE%\.cargo\bin;%ANDROID_HOME%\platform-tools;%PATH%"
call gradlew.bat --max-workers=3 -Pkotlin.compiler.execution.strategy=in-process :app:assembleDebug %*
if errorlevel 1 exit /b 1
copy /Y "app\build\outputs\apk\debug\app-debug.apk" "%~dp0Floris-Personal.apk"
exit /b %ERRORLEVEL%
