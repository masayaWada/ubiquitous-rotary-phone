# target/dist/TextEditer(jpackage の出力)を 1 つの exe にまとめる
param([Parameter(Mandatory)][string]$Version)
$ErrorActionPreference = 'Stop'
# csc.exe は / を区切りとして読めないことがあるので、\ にそろえる
$root = [IO.Path]::GetFullPath((Split-Path $PSScriptRoot))
$out = "$root\target\single"
New-Item -ItemType Directory -Force $out, "$root\target\launcher" | Out-Null
$zip = "$root\target\launcher\app.zip"
Remove-Item $zip -ErrorAction SilentlyContinue
[IO.Compression.ZipFile]::CreateFromDirectory("$root\target\dist\TextEditer", $zip, 'Optimal', $false)

$id = "$Version-" + (Get-FileHash $zip -Algorithm SHA256).Hash.Substring(0, 10).ToLower()
$source = "$root\target\launcher\Launcher.cs"
(Get-Content -Raw "$PSScriptRoot\Launcher.cs").Replace('@VERSION@', $Version).Replace('@ID@', $id) |
  Set-Content $source -Encoding utf8BOM
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:winexe /platform:x64 /optimize `
  "/out:$out\TextEditer.exe" "/win32icon:$PSScriptRoot\icon.ico" "/resource:$zip,app.zip" `
  /r:System.IO.Compression.dll /r:System.IO.Compression.FileSystem.dll /r:System.Windows.Forms.dll /r:System.Drawing.dll `
  $source
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
Get-Item "$out\TextEditer.exe" | Select-Object Name, Length
