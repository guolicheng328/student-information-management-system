@echo off
setlocal
cd /d "%~dp0"
if not exist "target\student-information-system.jar" (
  call mvn package
  if errorlevel 1 goto failed
)
java -Dfile.encoding=UTF-8 -Dsims.db=data/derby-english-preview -jar "target\student-information-system.jar" preview
if errorlevel 1 goto failed
exit /b 0
:failed
echo Project 2 could not start. Please check JDK 21+, Maven and the message above.
pause
exit /b 1
