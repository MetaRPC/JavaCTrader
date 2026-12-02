@echo off
REM Runs an example: run.bat 1 [--api-key=your_key]   (no number: shows the list)
cd /d "%~dp0"
call mvn -q compile exec:java "-Dexec.args=%*"
