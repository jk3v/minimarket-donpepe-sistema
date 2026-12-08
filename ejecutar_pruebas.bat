@echo off
cd /d "%~dp0"
java -cp "Minimarket_DonPepe_GUI.jar;lib/*" pe.com.donpepe.minimarket.MinimarketTddTestSuite
pause
