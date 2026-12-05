@echo off
REM Compiles the app and the JUnit tests, runs all 79 tests and writes test-results.csv.
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes build\test-classes
dir /s /b src\*.java > build\sources.txt
dir /s /b test\*.java > build\test-sources.txt
javac --release 17 -d build\classes @build\sources.txt || goto fail
javac --release 17 -cp "build\classes;lib\junit-4.13.2.jar" -d build\test-classes @build\test-sources.txt || goto fail
java -cp "build\classes;build\test-classes;lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar" com.itdesk.support.TestReportRunner test-results.csv
echo.
echo To measure statement and branch coverage as well, run:
echo   java -cp "build\classes;build\test-classes;lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar" com.itdesk.support.CoverageTracer coverage-report.txt
pause
exit /b 0
:fail
echo Compilation failed. Check that a JDK (17+) is installed.
pause
exit /b 1
