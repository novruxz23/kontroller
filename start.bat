@echo off
setlocal
cd /d "%~dp0"
title Pocket X360 - Telefon Xbox Controller

echo.
echo  ================================================
echo   POCKET X360 - Kurulum ve baslatma
echo  ================================================
echo.

where python >nul 2>nul
if errorlevel 1 (
  echo Python bulunamadi. Python 3.10 veya ustunu kurun:
  echo https://www.python.org/downloads/windows/
  echo Kurulumda "Add Python to PATH" secenegini isaretleyin.
  pause
  exit /b 1
)

if not exist ".venv\Scripts\python.exe" (
  echo [1/3] Python sanal ortami olusturuluyor...
  python -m venv .venv
  if errorlevel 1 goto :error
)

echo [2/3] Gerekli paketler kontrol ediliyor...
".venv\Scripts\python.exe" -m pip install --disable-pip-version-check -r requirements.txt
if errorlevel 1 goto :error

echo.
echo [3/3] Pocket X360 baslatiliyor...
echo Telefonunuzda PC ekranindaki adresi acin ve PIN kodunu girin.
echo.
".venv\Scripts\python.exe" server.py
if errorlevel 1 goto :error
pause
exit /b 0

:error
echo.
echo Bir hata olustu. Python kurulumunu ve internet baglantisini kontrol edin.
pause
exit /b 1
