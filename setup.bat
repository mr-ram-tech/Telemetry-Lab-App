@echo off
echo Setting up Telemetry Lab project...

echo Checking for Gradle...
gradle --version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Gradle not found. Please install Gradle 8.5+ and add it to PATH.
    echo Download from: https://gradle.org/install/
    pause
    exit /b 1
)

echo Gradle found. Setting up wrapper...
gradle wrapper --gradle-version 8.5

echo Setup complete!
echo.
echo You can now build the project using:
echo   .\gradlew.bat assembleDebug
echo.
echo Or open in Android Studio for easier development.
pause
