@echo off
setlocal
cd /d "%~dp0" || exit /b 1
chcp 65001 >nul
if not exist out mkdir out
javac --release 17 -encoding UTF-8 -d out -sourcepath src src/com/ridehailing/app/ChennaiRideApp.java src/com/ridehailing/check/SelfCheck.java
if errorlevel 1 exit /b 1
if /i "%~1"=="check" goto check
if /i "%~1"=="menu" goto menu
java -Dfile.encoding=UTF-8 -cp out com.ridehailing.app.ChennaiRideApp
exit /b %errorlevel%
:check
java -Dfile.encoding=UTF-8 -cp out com.ridehailing.check.SelfCheck
exit /b %errorlevel%
:menu
java -Dfile.encoding=UTF-8 -cp out com.ridehailing.app.ChennaiRideApp menu
exit /b %errorlevel%
