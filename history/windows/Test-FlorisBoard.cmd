@echo off
setlocal
cd /d "%~dp0"
set "ANDROID_HOME=D:\android-sdk"
set "ANDROID_AVD_HOME=D:\FlorisDev\avd"
set "TEMP=D:\FlorisDev\temp"
set "TMP=%TEMP%"
set "ADB=%ANDROID_HOME%\platform-tools\adb.exe"
set "PKG=dev.patrickgold.florisboard.personal"
set "IME=%PKG%/dev.patrickgold.florisboard.FlorisImeService"
set "TARGET=emulator-5580"
if not exist "Floris-Personal.apk" goto failed
"%ADB%" devices | findstr /B "%TARGET%" >nul
if errorlevel 1 start "" "%ANDROID_HOME%\emulator\emulator.exe" -avd FlorisTest -no-snapshot -gpu swiftshader_indirect -cores 2 -port 5580
set /a tries=0
:boot
set /a tries+=1
if %tries% GTR 100 goto failed
"%ADB%" -s %TARGET% shell getprop sys.boot_completed 2>nul | findstr 1 >nul
if errorlevel 1 (
  ping.exe -n 3 127.0.0.1 >nul
  goto boot
)
"%ADB%" -s %TARGET% emu avd name | findstr /B "FlorisTest" >nul
if errorlevel 1 goto failed
"%ADB%" -s %TARGET% shell input keyevent 82
"%ADB%" -s %TARGET% shell pm path %PKG% | findstr /B package >nul
if errorlevel 1 goto install
if /i "%~1"=="update" goto install
goto launch
:install
"%ADB%" -s %TARGET% install -r "Floris-Personal.apk"
if errorlevel 1 goto failed
ping.exe -n 3 127.0.0.1 >nul
:launch
"%ADB%" -s %TARGET% shell settings put secure show_ime_with_hard_keyboard 1
"%ADB%" -s %TARGET% shell ime enable %IME%
"%ADB%" -s %TARGET% shell ime set %IME%
"%ADB%" -s %TARGET% shell am start -n %PKG%/dev.patrickgold.florisboard.app.FlorisAppActivity
exit /b %ERRORLEVEL%
:failed
echo Could not start FlorisTest or install Floris-Personal.apk. Check the emulator and build output.
pause
exit /b 1
