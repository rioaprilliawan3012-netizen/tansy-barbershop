@echo off
cd /d "%~dp0"
if exist build\classes rmdir /s /q build\classes
mkdir build\classes
dir /s /b src\*.java > build\sources.txt
javac -encoding UTF-8 -cp "lib\*" -d build\classes @build\sources.txt
if errorlevel 1 exit /b 1
mkdir build\classes\tansy\sql
copy /y src\tansy\sql\*.sql build\classes\tansy\sql\ >nul
echo Build selesai: build\classes
