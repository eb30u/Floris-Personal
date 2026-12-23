function Invoke-FlorisTestDevice { & D:\android-sdk\platform-tools\adb.exe -s emulator-5582 @args }
function Read-FlorisScreen {
 Start-Sleep -Milliseconds 800
 Invoke-FlorisTestDevice shell uiautomator dump /sdcard/check.xml | Out-Null
 [xml]$ui=(Invoke-FlorisTestDevice shell cat /sdcard/check.xml)
 $ui.SelectNodes('//node') | Where-Object { $_.text -or $_.'content-desc' -or $_.class -match 'EditText' } | ForEach-Object { "$($_.text) $($_.'content-desc') $($_.bounds)" }
}
