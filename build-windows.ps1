$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$version = '8.9'
$base = "https://services.gradle.org/distributions/gradle-$version-bin.zip"
$cache = Join-Path $env:LOCALAPPDATA 'TouchFixBuild'
$zip = Join-Path $cache "gradle-$version-bin.zip"
$gradle = Join-Path $cache "gradle-$version\bin\gradle.bat"
New-Item -ItemType Directory -Force $cache | Out-Null
if (!(Test-Path $gradle)) {
    if (!(Test-Path $zip)) { Invoke-WebRequest $base -OutFile $zip -UseBasicParsing }
    $expected = (Invoke-WebRequest "$base.sha256" -UseBasicParsing).Content.Trim().ToLowerInvariant()
    $actual = (Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actual -ne $expected) { throw 'SHA-256 do Gradle não confere; apague o ZIP e tente novamente.' }
    Expand-Archive $zip -DestinationPath $cache -Force
}
if (!$env:JAVA_HOME) {
    $jbr = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
    if (Test-Path "$jbr\bin\java.exe") { $env:JAVA_HOME=$jbr }
}
if (!$env:ANDROID_HOME -and !$env:ANDROID_SDK_ROOT) {
    $sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
    if (Test-Path $sdk) { $env:ANDROID_HOME=$sdk }
}
& $gradle --no-daemon assembleDebug
if ($LASTEXITCODE -ne 0) { throw "Falha Gradle ($LASTEXITCODE)" }
Write-Host "APK: $PSScriptRoot\app\build\outputs\apk\debug\app-debug.apk"
