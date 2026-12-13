@echo off
setlocal
cd /d "%~dp0"
where gradle >nul 2>nul
if errorlevel 1 (
  if not exist gradlew.bat (
    echo Gradle 8.9 or a Gradle wrapper is required. See README.md.
    exit /b 1
  )
)
if exist gradlew.bat (
  call gradlew.bat --no-daemon assembleDebug
) else (
  call gradle --no-daemon assembleDebug
)
if errorlevel 1 exit /b 1
copy /y "app\build\outputs\apk\debug\app-debug.apk" "FocusGuard.apk" >nul
if errorlevel 1 exit /b 1
echo APK created: %CD%\FocusGuard.apk
