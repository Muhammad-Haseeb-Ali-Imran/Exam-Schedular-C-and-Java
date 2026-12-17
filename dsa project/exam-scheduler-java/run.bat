@echo off
cd /d "%~dp0"
for /d %%D in ("%USERPROFILE%\tools\jdk-21*") do set "JAVA_HOME=%%D"
set "PATH=%JAVA_HOME%\bin;%USERPROFILE%\tools\apache-maven-3.9.9\bin;%PATH%"

if not exist "..\..\c++ implementation\exam_scheduler.exe" (
  echo [INFO] Building C++ backend first...
  call "..\..\c++ implementation\run.bat" sample >nul
)

mvn javafx:run
pause
