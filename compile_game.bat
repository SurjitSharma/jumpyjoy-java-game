@echo off
echo Compiling Project...
if not exist "build\classes" mkdir "build\classes"
dir /s /B src\*.java > sources.txt
javac -d build\classes -cp "lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\slf4j-simple.jar" @sources.txt
del sources.txt
echo Compilation complete.
pause
