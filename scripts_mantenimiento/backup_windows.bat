@echo off
cd /d "%~dp0\.."
if not exist "backups_sqlite" mkdir backups_sqlite
powershell -NoProfile -Command "Compress-Archive -Path 'logs\*','src\main\resources\schema_sqlite.sql' -DestinationPath ('backups_sqlite\backup_programado_' + (Get-Date -Format 'yyyyMMdd_HHmmss') + '.zip') -Force"
powershell -NoProfile -Command "Get-ChildItem 'backups_sqlite\*.zip' | Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-30) } | Remove-Item -Force"
