@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "oldCodePage="
for /f "tokens=2 delims=:" %%C in ('chcp') do set "oldCodePage=%%C"
chcp 65001 >nul
set "result=1"
pushd "%~dp0" 2>nul
if errorlevel 1 (
    echo [Weblog] 无法进入项目目录，请确认脚本与项目一起存放。
    goto finish
)
where.exe /q node.exe
if errorlevel 1 (
    echo [Weblog] 找不到 Node.js，请检查 PATH 中的 node.exe。
    goto leave
)
if not exist "scripts\weblog.mjs" (
    echo [Weblog] 缺少 scripts\weblog.mjs，请检查项目文件。
    goto leave
)
node.exe -e "const [m,n]=process.versions.node.split('.').map(Number);process.exit((m===22&&n>=18)||(m===24&&n>=12)||m>24?0:1)"
if errorlevel 1 (
    echo [Weblog] 需要 Node.js 22.18 或更高的 22.x 版本，或 24.12 及以上版本。
    goto leave
)
if /i "%~1"=="stop" (
    node.exe scripts\weblog.mjs stop
) else (
    node.exe scripts\weblog.mjs start
)
set "result=%errorlevel%"
:leave
popd
:finish
if not "%result%"=="0" (
    echo [Weblog] 请按上方提示排查。脚本不会安装任何软件或依赖。
    pause
) else if /i "%~1"=="stop" (
    pause
)
if defined oldCodePage chcp %oldCodePage% >nul
exit /b %result%
