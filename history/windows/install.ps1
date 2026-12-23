. .\work\device.ps1
$apk=Get-ChildItem outputs/FlorisBoard/app/build/intermediates/apk/debug -Filter *.apk | Select-Object -First 1
if (!$apk) {throw "APK missing"}
& D:\android-sdk\build-tools\36.0.0\apksigner.bat verify --verbose $apk.FullName
if ($LASTEXITCODE -ne 0) {throw "APK signature"}
Invoke-FlorisTestDevice install -r --abi arm64-v8a $apk.FullName
if ($LASTEXITCODE -ne 0) {throw "APK install"}
Invoke-FlorisTestDevice shell ime enable dev.patrickgold.florisboard.debug/dev.patrickgold.florisboard.FlorisImeService
Invoke-FlorisTestDevice shell ime set dev.patrickgold.florisboard.debug/dev.patrickgold.florisboard.FlorisImeService
Invoke-FlorisTestDevice shell am start -W -n dev.patrickgold.florisboard.debug/dev.patrickgold.florisboard.app.FlorisAppActivity
