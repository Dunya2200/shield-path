@echo off
chcp 65001 >nul
cd /d "%~dp0"
if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
    set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
)

echo [1/3] Building fresh Release Android APK...
call gradlew.bat :android:assembleRelease --console=plain
if errorlevel 1 (
    echo APK build failed!
    pause >nul
    exit /b 1
)

echo [2/3] Compiling local Wi-Fi share server...
"%JAVA_HOME%\bin\javac.exe" -encoding UTF-8 tools\ApkShareServer.java
if errorlevel 1 (
    echo Failed to compile ApkShareServer!
    pause >nul
    exit /b 1
)

echo [3/3] Opening QR download page and starting Wi-Fi server on port 8080...
start "" "http://localhost:8080/"
"%JAVA_HOME%\bin\java.exe" -cp tools ApkShareServer
pause >nul
