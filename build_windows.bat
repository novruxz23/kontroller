@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title Pocket X360 - EXE Builder

echo.
echo  ================================================
echo   POCKET X360 - WINDOWS EXE DERLEYICI
echo  ================================================
echo.

where py >nul 2>nul
if errorlevel 1 (
  where python >nul 2>nul
  if errorlevel 1 (
    echo Python 3.10+ bulunamadi. https://www.python.org/downloads/windows/
    pause
    exit /b 1
  )
  set PYTHON=python
) else (
  set PYTHON=py -3
)

if not exist ".build-venv\Scripts\python.exe" (
  echo [1/4] Derleme ortami hazirlaniyor...
  %PYTHON% -m venv .build-venv
  if errorlevel 1 goto :error
)

echo [2/4] Paketler yukleniyor...
".build-venv\Scripts\python.exe" -m pip install --upgrade pip
if errorlevel 1 goto :error
".build-venv\Scripts\python.exe" -m pip install -r requirements.txt pyinstaller
if errorlevel 1 goto :error

echo [3/4] PocketX360.exe derleniyor...
".build-venv\Scripts\python.exe" -m PyInstaller --noconfirm --clean --onefile --console --name PocketX360 --add-data "index.html;." --collect-all vgamepad --collect-all fastapi --collect-all starlette --collect-all uvicorn --collect-all websockets --collect-submodules uvicorn server.py
if errorlevel 1 goto :error

echo.
echo [4/4] Tamamlandi!
echo EXE: %CD%\dist\PocketX360.exe
echo Bu EXE'yi tek basina baska bir Windows PC'ye kopyalayabilirsin.
echo ViGEmBus sanal gamepad surucusu hedef PC'de ayrica kurulu olmalidir.
echo.
pause
exit /b 0

:error
echo.
echo Derleme basarisiz. Internet baglantisini ve Python kurulumunu kontrol et.
pause
exit /b 1
