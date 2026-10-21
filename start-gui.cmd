@echo off
setlocal
cd /d "%~dp0"
if not exist "target\student-information-system.jar" (
  call mvn package
  if errorlevel 1 goto failed
)
java -Dfile.encoding=UTF-8 -jar "target\student-information-system.jar" gui
if errorlevel 1 goto failed
exit /b 0
:failed
echo Check JDK 21+, Maven and the error above.
pause
exit /b 1
