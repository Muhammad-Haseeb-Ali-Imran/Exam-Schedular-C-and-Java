@echo off
cd /d "%~dp0"
for /d %%D in ("%USERPROFILE%\tools\jdk-21*") do set "JAVA_HOME=%%D"
set "PATH=%JAVA_HOME%\bin;%USERPROFILE%\tools\apache-maven-3.9.9\bin;%PATH%"
mvn javafx:run
pause
