@echo off
setlocal
if defined JAVA_HOME goto run
where java >nul 2>nul
if not errorlevel 1 goto run
if exist "C:\Users\BeePro\AppData\Local\Programs\temurin-21\jdk-21.0.13.1+2\bin\java.exe" set "JAVA_HOME=C:\Users\BeePro\AppData\Local\Programs\temurin-21\jdk-21.0.13.1+2"
:run
pushd "%~dp0"
call "%~dp0gradlew.bat" :hui-os:run %*
set "HATOS_EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %HATOS_EXIT_CODE%
