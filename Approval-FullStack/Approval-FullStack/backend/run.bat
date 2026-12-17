@echo off
setlocal
cd /d "%~dp0"
java -jar approval-workflow.jar
if errorlevel 1 pause
