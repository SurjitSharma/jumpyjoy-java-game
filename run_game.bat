@echo off
if not exist "lib\sqlite-jdbc.jar" (
    echo [ERROR] lib\sqlite-jdbc.jar not found.
    echo Please make sure the jars are downloaded in the 'lib' folder.
    exit /b 1
)

echo Found libraries. Starting game...
set CLASSPATH=build\classes;src;lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\slf4j-simple.jar

java -cp "%CLASSPATH%" com.Aman.tilegame.GameEngine
