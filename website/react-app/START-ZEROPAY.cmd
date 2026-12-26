@echo off
cd /d "%~dp0"
where node >nul 2>nul
if errorlevel 1 (
  echo Install Node.js LTS, then try again. You can also open ZeroPay-Dashboard.html without Node.
  pause
  exit /b 1
)
if not exist node_modules (
  call npm.cmd ci
  if errorlevel 1 (
    echo Dependency install failed.
    pause
    exit /b 1
  )
)
echo Open the Local address below in your browser.
call npm.cmd run dev
pause
