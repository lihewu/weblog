@echo off
setlocal
chcp 65001 >nul
pushd "%~dp0" || exit /b 1
where node.exe >nul 2>&1
if errorlevel 1 (
  echo [Weblog] 缺少 Node.js，请检查开发环境。
  pause
  popd
  exit /b 1
)
node.exe scripts\admin.mjs
set "RESULT=%ERRORLEVEL%"
popd
pause
exit /b %RESULT%
