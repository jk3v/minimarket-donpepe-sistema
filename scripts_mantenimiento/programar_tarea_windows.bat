@echo off
schtasks /Create /SC DAILY /TN "MinimarketDonPepe_BackupDiario" /TR "\"%~dp0backup_windows.bat\"" /ST 22:30 /F
pause
