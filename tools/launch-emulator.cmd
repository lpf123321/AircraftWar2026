@echo off
setlocal
set "JAVA_HOME=C:\Program Files\OpenJDK25U-jdk_x64_windows_hotspot_25_36\jdk-25+36"
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "AVD=AircraftWar_API35"
set "SERIAL=emulator-5554"
set "APK=C:\Users\34012\Desktop\SoftwarePractice\AircraftWar\app\build\outputs\apk\debug\app-debug.apk"
set "SERVER_DIR=C:\Users\34012\Desktop\SoftwarePractice\server"

if not exist "%SDK%\emulator\emulator.exe" (
    echo Android emulator not found: %SDK%\emulator\emulator.exe
    pause
    exit /b 1
)

echo Checking AircraftWar server...
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 8888 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if errorlevel 1 (
    echo Starting AircraftWar server...
    start "AircraftWar Server" /D "%SERVER_DIR%" cmd /k gradlew.bat run
    echo Waiting for server to start...
    timeout /t 15 /nobreak >nul
)

echo Starting Android emulator...
"%SDK%\platform-tools\adb.exe" devices | findstr /C:"emulator-5554" >nul
if errorlevel 1 (
    start "" "%SDK%\emulator\emulator.exe" -avd %AVD% -no-snapshot -gpu swiftshader_indirect
) else (
    echo Emulator is already running.
)

echo Waiting for emulator to boot...
:wait_boot
set "BOOT="
"%SDK%\platform-tools\adb.exe" -s %SERIAL% wait-for-device >nul 2>&1
for /f "delims=" %%b in ('"%SDK%\platform-tools\adb.exe" -s %SERIAL% shell getprop sys.boot_completed 2^>nul') do set "BOOT=%%b"
if not "%BOOT%"=="1" (
    timeout /t 2 /nobreak >nul
    goto wait_boot
)

if exist "%APK%" (
    echo Installing AircraftWar...
    "%SDK%\platform-tools\adb.exe" -s %SERIAL% install -r "%APK%" >nul
)

echo Starting AircraftWar...
"%SDK%\platform-tools\adb.exe" -s %SERIAL% shell am start -n edu.hitsz/.MainActivity
exit /b 0
