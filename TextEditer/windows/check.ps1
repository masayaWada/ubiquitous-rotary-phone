# 1 つの exe が、データの場所を正しく選んで起動することを確かめる
param([Parameter(Mandatory)][string]$Version)
$exe = "$(Split-Path $PSScriptRoot)/target/single/TextEditer.exe"
$documents = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'TextEditer/config'
$plain = "$env:RUNNER_TEMP/plain"
$beside = "$env:RUNNER_TEMP/日本語 フォルダ"
New-Item -ItemType Directory $plain, "$beside/config/FolderInfo" | Out-Null
Copy-Item $exe $plain
Copy-Item $exe $beside
Set-Content "$beside/config/ProjectInfo.csv" '作品,p1,p1.properties'
Set-Content "$beside/config/FolderInfo/p1.properties" 'HiddenFlg=false'

function Wait-Windows([int]$count) {
  foreach ($i in 1..120) {
    Start-Sleep -Milliseconds 500
    $found = @(Get-Process TextEditer -ErrorAction SilentlyContinue | Where-Object MainWindowTitle -eq "TextEditer ver$Version")
    if ($found.Count -eq $count) { return $i / 2 }
  }
  Get-Process TextEditer -ErrorAction SilentlyContinue | Format-Table Id, MainWindowTitle, Path | Out-Host
  Write-Host "NG 窓が $count つにならない"; exit 1
}
function Assert($ok, $what) { Write-Host "$($ok ? 'OK' : 'NG') $what"; if (-not $ok) { $script:failed = $true } }

# 続けて 2 つ開く。展開は 1 回だけで、どちらも起動する
Start-Process "$plain/TextEditer.exe"
Start-Process "$beside/TextEditer.exe"
Write-Host "初回の起動: $(Wait-Windows 2) 秒"
Assert (Test-Path "$documents/TmpData.properties") 'config がなければドキュメントに保存'
Assert (Test-Path "$beside/config/TmpData.properties") '日本語のフォルダでも、隣の config を使う'
Assert (@(Get-ChildItem $beside -Filter 'config-backup-*').Count -eq 1) '古いデータの控えを取る'
Assert (@(Get-ChildItem $plain).Count -eq 1) 'exe の隣には何も作らない'
Get-Process TextEditer | Stop-Process; Start-Sleep 2

# 前の版の展開先は片付け、2 回目は展開しない
$apps = "$env:LOCALAPPDATA/TextEditer/app"
New-Item -ItemType Directory "$apps/1.0.0-old" | Out-Null
$before = (Get-ChildItem $apps -Filter "$Version-*").CreationTimeUtc
Start-Process "$plain/TextEditer.exe"
Write-Host "2 回目の起動: $(Wait-Windows 1) 秒"
Assert (@(Get-ChildItem $apps).Count -eq 1) '前の版を片付ける'
Assert ((Get-ChildItem $apps).CreationTimeUtc -eq $before) '2 回目は展開しない'
Get-Process TextEditer | Stop-Process
if ($failed) { exit 1 }
