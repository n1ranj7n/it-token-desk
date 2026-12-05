@echo off
REM Compiles IT Token Desk from source and builds ITTokenDesk.jar (needs JDK 17 or newer).
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes
dir /s /b src\*.java > build\sources.txt
javac --release 17 -d build\classes @build\sources.txt
if errorlevel 1 goto fail
jar --create --file ITTokenDesk.jar --main-class com.itdesk.Main -C build\classes .
if errorlevel 1 goto fail
echo.
echo Build OK. Start the app with run.bat
pause
exit /b 0
:fail
echo.
echo Build FAILED. Check that a JDK (17+) is installed and javac is on the PATH.
pause
exit /b 1
