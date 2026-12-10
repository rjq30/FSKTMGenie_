@echo off
setlocal
cd /d "%~dp0"

if defined JAVA_HOME (
  set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"
  set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVAC_CMD=javac"
  set "JAVA_CMD=java"
)

if not exist build\classes mkdir build\classes
"%JAVAC_CMD%" --release 21 -d build\classes src\fskmgenie\*.java
if errorlevel 1 (
  echo Could not compile FSKTMGenie. Make sure Java 21 is installed and available.
  pause
  exit /b 1
)

"%JAVA_CMD%" -cp build\classes fskmgenie.Main --web
pause
