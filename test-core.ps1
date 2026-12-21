$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$j=Join-Path $env:JAVA_HOME 'bin\javac.exe'
if(!(Test-Path $j)){$j='C:\Program Files\Java\jdk-25.0.4.1\bin\javac.exe'}
if(!(Test-Path $j)){$j=(Get-Command javac).Source}
$java=Join-Path (Split-Path $j) 'java.exe'
New-Item -ItemType Directory -Force .build | Out-Null
& $j -d .build core/src/main/java/ronin/core/Combat.java core/src/test/java/ronin/core/CombatTest.java
if($LASTEXITCODE -ne 0){throw 'Compilation failed'}
& $java -cp .build ronin.core.CombatTest shared/attacks.csv
if($LASTEXITCODE -ne 0){throw 'Tests failed'}

