@echo off
setlocal
cd /d "%~dp0"
java -jar target/student-information-system.jar
if errorlevel 1 pause
