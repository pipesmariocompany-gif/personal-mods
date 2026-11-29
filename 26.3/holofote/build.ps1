# Compila o Holofote sem Gradle: o 26.3 nao e ofuscado, entao da pra usar o javac direto contra o jar do jogo.
# Usa o que ja esta instalado no perfil Fabric 26.3 (jogo, bibliotecas, Fabric API, Flashback).
param(
  [string]$Minecraft = "$env:APPDATA\.minecraft",
  [string]$Profile = "main 26.3",
  [string]$Version = "0.7.0"
)
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$jdk = "$Minecraft\runtime\java-runtime-epsilon\windows\java-runtime-epsilon\bin"
$game = "$Minecraft\versions\$Profile"
$out = "$root\build"
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force "$out\classes", "$out\nested" | Out-Null
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem

$cp = @("$game\$Profile.jar")
$json = Get-Content "$game\$Profile.json" -Raw | ConvertFrom-Json
foreach ($lib in $json.libraries) {
  if ($lib.downloads.artifact.path) { $path = "$Minecraft\libraries\$($lib.downloads.artifact.path)" }
  else { $p = $lib.name.Split(':'); $path = "$Minecraft\libraries\$($p[0].Replace('.','\'))\$($p[1])\$($p[2])\$($p[1])-$($p[2]).jar" }
  if (Test-Path $path) { $cp += $path }
}
$mods = @(Get-ChildItem "$game\mods\fabric-api-*.jar" | Sort-Object Name | Select-Object -Last 1) + @(Get-ChildItem "$game\mods\Flashback-*.jar" | Select-Object -First 1)
foreach ($mod in $mods) {
  $cp += $mod.FullName
  $zip = [IO.Compression.ZipFile]::OpenRead($mod.FullName)
  foreach ($e in $zip.Entries) { if ($e.FullName -like 'META-INF/jars/*.jar') { [IO.Compression.ZipFileExtensions]::ExtractToFile($e, "$out\nested\$($e.Name)", $true) } }
  $zip.Dispose()
}
$cp += (Get-ChildItem "$out\nested\*.jar").FullName

$utf8 = New-Object Text.UTF8Encoding($false)
[IO.File]::WriteAllText("$out\javac.args", "-proc:none`n-encoding utf-8`n--release 25`n-cp `"$(($cp -join ';').Replace('\','/'))`"`n-d `"$("$out\classes".Replace('\','/'))`"`n", $utf8)
$sources = (Get-ChildItem "$root\src" -Recurse -Filter *.java).FullName | ForEach-Object { '"' + $_.Replace('\','/') + '"' }
[IO.File]::WriteAllText("$out\sources.args", ($sources -join "`n"), $utf8)
& "$jdk\javac.exe" "@$out\javac.args" "@$out\sources.args"
if ($LASTEXITCODE -ne 0) { throw "javac falhou" }

# jar com barras normais nos nomes (o ZipFile.CreateFromDirectory do .NET antigo grava barras invertidas)
& "$jdk\jar.exe" --create --file "$out\holofote-$Version.jar" -C "$out\classes" . -C "$root\res" .
if ($LASTEXITCODE -ne 0) { throw "jar falhou" }
Write-Output "ok: $out\holofote-$Version.jar"