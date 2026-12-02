@REM Maven Wrapper startup script for Windows
@echo off
setlocal enabledelayedexpansion

set "MAVEN_VERSION=3.9.6"
set "MAVEN_DIST_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MAVEN_BIN=%MAVEN_DIST_DIR%\bin\mvn.cmd"

if exist "%MAVEN_BIN%" (
    call "%MAVEN_BIN%" %*
    exit /b %ERRORLEVEL%
)

echo Cached Maven %MAVEN_VERSION% not found at "%MAVEN_DIST_DIR%".
echo Downloading Apache Maven %MAVEN_VERSION%...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$distDir = '%USERPROFILE%\.m2\wrapper\dists'; " ^
  "$zipPath = Join-Path $env:TEMP 'apache-maven-%MAVEN_VERSION%-bin.zip'; " ^
  "New-Item -ItemType Directory -Force -Path $distDir | Out-Null; " ^
  "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile $zipPath; " ^
  "Expand-Archive -Path $zipPath -DestinationPath $distDir -Force; " ^
  "Remove-Item $zipPath -Force"

if not exist "%MAVEN_BIN%" (
    echo ERROR: Failed to provision Maven %MAVEN_VERSION%.
    exit /b 1
)

call "%MAVEN_BIN%" %*
exit /b %ERRORLEVEL%
