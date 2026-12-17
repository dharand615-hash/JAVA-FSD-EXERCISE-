@echo off
cd /d "%~dp0"
echo Starting the local demo with sample data. Requires Java 21.
echo Open http://localhost:8080/swagger-ui/index.html when Demo ready appears.
echo Keep this window open. Press Ctrl+C to stop.
java -cp "demo/classes;demo/lib/*" Demo
if errorlevel 1 pause
