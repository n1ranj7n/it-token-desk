@echo off
REM Starts IT Token Desk. Data is saved in the "data" folder next to this file.
REM Use "run.bat --reset" to wipe the data and start again with fresh demo data.
cd /d "%~dp0"
java -jar ITTokenDesk.jar %*
if errorlevel 1 (
  echo.
  echo Could not start. Install Java 17 or newer from https://adoptium.net and try again.
  pause
)
