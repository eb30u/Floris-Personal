@echo off
setlocal
cd /d "%~dp0"
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
set "PATH=%USERPROFILE%\.cargo\bin;%ANDROID_HOME%\platform-tools;%PATH%"
call gradlew.bat --max-workers=3 -Pkotlin.compiler.execution.strategy=in-process :app:assembleDebug %*
if errorlevel 1 exit /b 1
copy /Y "app\build\outputs\apk\debug\app-debug.apk" "%~dp0Floris-Personal.apk"
exit /b %ERRORLEVEL%
