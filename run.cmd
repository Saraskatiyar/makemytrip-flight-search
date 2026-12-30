@echo off
cd /d "%~dp0"
call mvnw.cmd test
set "rc=%errorlevel%"
echo Report: "%cd%\target\surefire-reports\index.html"
pause
exit /b %rc%
