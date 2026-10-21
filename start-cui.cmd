@echo off
setlocal
cd /d "%~dp0"
if not exist "target\student-information-system.jar" (
  call mvn package
  if errorlevel 1 exit /b 1
)
java -Dfile.encoding=UTF-8 -jar "target\student-information-system.jar" cui
pause
