@echo off
cd /d "%~dp0"
if not exist build\classes\tansy call build.bat
java -cp "build\classes;lib\*" tansy.Main
