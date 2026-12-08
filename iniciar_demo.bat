@echo off
cd /d "%~dp0"
set "JAVA_CMD=java"
where java >nul 2>nul
if %ERRORLEVEL% EQU 0 goto :RUN
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_CMD=%JAVA_HOME%\bin\java.exe" & goto :RUN
for /d %%D in ("C:\Program Files\Java\jdk*" "C:\Program Files\Eclipse Adoptium\jdk*" "C:\Program Files\Microsoft\jdk*" "%USERPROFILE%\.jdks\*") do (
    if exist "%%~fD\bin\java.exe" set "JAVA_CMD=%%~fD\bin\java.exe" & goto :RUN
)
:RUN
start "" "%JAVA_CMD%" -jar "Minimarket_DonPepe_GUI.jar"
