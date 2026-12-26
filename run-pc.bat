@echo off
chcp 65001 >nul
cd /d "%~dp0"
if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
    set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
)
echo Launching Shield Path on PC...
call gradlew.bat :desktop:run --console=plain
if errorlevel 1 (
    echo.
    echo Launch failed! Press any key to close.
    pause >nul
)
