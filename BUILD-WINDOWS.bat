@echo off
setlocal
java -version 2>&1 | findstr /C:"25." >nul
if errorlevel 1 (
  echo This mod targets Minecraft 26.3 and requires Java JDK 25 to build.
  echo Install JDK 25, then reopen this window.
  pause
  exit /b 1
)
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle was not found. Install Gradle 9.7.1 or newer and add it to PATH.
  pause
  exit /b 1
)
gradle build
if errorlevel 1 exit /b %errorlevel%
echo.
echo Finished. Copy build\libs\arg-horror-mod-1.0.0.jar into your Minecraft mods folder.
pause
