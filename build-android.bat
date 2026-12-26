@echo off
chcp 65001 >nul
cd /d "%~dp0"
if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
    set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
)
echo Building Android Debug APK...
call gradlew.bat :android:assembleDebug --console=plain
if errorlevel 1 (
    echo.
    echo Build failed!
    pause >nul
) else (
    echo.
    echo APK ready: android\build\outputs\apk\debug\android-debug.apk
    pause >nul
)
