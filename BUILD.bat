@echo off
call gradlew.bat build
if errorlevel 1 (echo Build failed) else (echo Jar is in build\libs)
pause
