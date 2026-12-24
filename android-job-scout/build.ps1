param([switch]$Release)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$bt = Join-Path $sdk 'build-tools\35.0.0'
$jar = Join-Path $sdk 'platforms\android-35\android.jar'
if (!$env:JAVA_HOME) { throw 'Set JAVA_HOME to the JDK directory.' }
$java = Join-Path $env:JAVA_HOME 'bin'
foreach ($tool in @($jar, "$bt\aapt.exe", "$java\javac.exe")) { if (!(Test-Path -LiteralPath $tool)) { throw "Missing build dependency: $tool" } }
$env:JAVA_HOME = Split-Path $java
$env:Path = "$java;$env:Path"
$build = Join-Path $root 'build'
$scratch = Join-Path ([System.IO.Path]::GetTempPath()) ('jobscout-build-' + [guid]::NewGuid().ToString('N'))
$classesDir = Join-Path $scratch 'classes'
$dexDir = Join-Path $scratch 'dex'
New-Item -ItemType Directory -Force -Path $build, $classesDir, $dexDir | Out-Null
$manifest = Join-Path $build 'AndroidManifest.xml'
$manifestText = Get-Content -LiteralPath "$root\AndroidManifest.xml" -Raw -Encoding UTF8
if ($Release) { $manifestText = $manifestText.Replace('android:debuggable="true"','android:debuggable="false"') }
[System.IO.File]::WriteAllText($manifest, $manifestText, [System.Text.UTF8Encoding]::new($false))
function Run([string]$cmd, [string[]]$arguments) {
    & $cmd @arguments
    if ($LASTEXITCODE -ne 0) { throw "$cmd failed ($LASTEXITCODE)" }
}
Run "$bt\aapt.exe" @('package','-f','-M',$manifest,'-S',"$root\res",'-I',$jar,'-F',"$build\unsigned.apk")
$sources = @(Get-ChildItem "$root\src\main\java" -Filter '*.java' -Recurse | ForEach-Object { $_.FullName })
Run "$java\javac.exe" (@('-encoding','UTF-8','--release','8','-classpath',$jar,'-d',$classesDir) + $sources)
$classArchive = Join-Path $scratch 'classes.jar'
Run "$java\jar.exe" @('cf', $classArchive, '-C', $classesDir, '.')
Run "$bt\d8.bat" @('--min-api','26','--lib',$jar,'--output',$dexDir,$classArchive)
Push-Location $dexDir
try { Run "$bt\aapt.exe" @('add',"$build\unsigned.apk",'classes.dex') } finally { Pop-Location }
Run "$bt\zipalign.exe" @('-f','4',"$build\unsigned.apk","$build\aligned.apk")
$keystore = Join-Path $env:LOCALAPPDATA 'codex-android\jobscout-debug.keystore'
New-Item -ItemType Directory -Force -Path (Split-Path $keystore) | Out-Null
if (!(Test-Path $keystore)) { Run "$java\keytool.exe" @('-genkeypair','-keystore',$keystore,'-storepass','android','-keypass','android','-alias','jobscout','-dname','CN=Job Scout Debug','-keyalg','RSA','-validity','10000') }
$apk = if($Release) { "$build\jobscout.apk" } else { "$build\jobscout-test.apk" }
Run "$bt\apksigner.bat" @('sign','--ks',$keystore,'--ks-pass','pass:android','--key-pass','pass:android','--out',$apk,"$build\aligned.apk")
Run "$bt\apksigner.bat" @('verify',$apk)
$resolvedScratch = (Resolve-Path -LiteralPath $scratch).Path
$resolvedTemp = (Resolve-Path -LiteralPath ([System.IO.Path]::GetTempPath())).Path.TrimEnd('\') + '\'
if (-not $resolvedScratch.StartsWith($resolvedTemp, [System.StringComparison]::OrdinalIgnoreCase) -or
    (Split-Path -Leaf $resolvedScratch) -notmatch '^jobscout-build-[0-9a-f]{32}$') { throw "Unexpected intermediate path: $resolvedScratch" }
Remove-Item -LiteralPath $resolvedScratch -Recurse -Force
Write-Output "Built $apk"
