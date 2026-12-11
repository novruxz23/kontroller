@echo off
setlocal
cd /d "%~dp0android-app"
title Pocket X360 - APK Builder

echo.
echo Android SDK ve Gradle kurulu olmali. Android Studio kullanman onerilir.
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle PATH icinde bulunamadi.
  echo Android Studio'da android-app klasorunu acip Gradle Sync yap,
  echo sonra Build ^> Build Bundle(s) / APK(s) ^> Build APK(s) sec.
  pause
  exit /b 1
)

gradle assembleDebug
if errorlevel 1 goto :error

echo.
echo APK hazir: %CD%\app\build\outputs\apk\debug\app-debug.apk
pause
exit /b 0
:error
echo APK derlenemedi. Android SDK Platform 35 ve JDK 17+ gereklidir.
pause
exit /b 1
