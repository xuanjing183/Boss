$ErrorActionPreference = 'Stop'
$out = Join-Path $PSScriptRoot 'build\test-classes'
New-Item -ItemType Directory -Force -Path $out | Out-Null
$sources = Get-ChildItem "$PSScriptRoot\src\main\java" -Recurse -Filter '*.java' |
    Where-Object { -not (Select-String -LiteralPath $_.FullName -Pattern '^import android\.' -Quiet) }
$tests = Get-ChildItem "$PSScriptRoot\tests" -Filter '*Test.java' |
    Where-Object { $_.Name -ne 'YingjieshengEvidenceTest.java' }
& "$env:JAVA_HOME\bin\javac.exe" -encoding UTF-8 -d $out $sources.FullName $tests.FullName
if ($LASTEXITCODE) { throw 'Test compilation failed' }
foreach ($test in $tests) {
    & "$env:JAVA_HOME\bin\java.exe" -cp $out $test.BaseName
    if ($LASTEXITCODE) { throw $test.Name }
}
Write-Output "$($tests.Count) test classes passed"
