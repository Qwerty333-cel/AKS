@echo off
setlocal
cd /d "%~dp0"
set "JAR=spring\target\campus.jar"
if not exist "%JAR%" set "JAR=campus.jar"
if not exist "%JAR%" (
  echo Run mvn clean verify first.
  pause
  exit /b 1
)
java -jar "%JAR%" %*
if errorlevel 1 (
  pause
  exit /b 1
)
