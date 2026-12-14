@echo off
setlocal
if not defined JAVA_HOME set "JAVA_HOME=C:\Users\BeePro\AppData\Local\Programs\temurin-21\jdk-21.0.13.1+2"
set PATH=%JAVA_HOME%\bin;%PATH%
pushd "%~dp0"
call "%~dp0gradlew.bat" :hui-os:run
set "HUI_EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %HUI_EXIT_CODE%
