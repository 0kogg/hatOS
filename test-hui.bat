@echo off
setlocal
set JAVA_HOME=C:\Users\BeePro\AppData\Local\Programs\temurin-21\jdk-21.0.13.1+2
set PATH=%JAVA_HOME%\bin;%PATH%
call "%~dp0gradlew.bat" :hui-os:run
