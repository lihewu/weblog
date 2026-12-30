@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "oldCodePage="
for /f "tokens=2 delims=:" %%C in ('chcp') do set "oldCodePage=%%C"
chcp 65001 >nul

pushd "%~dp0weblog-vue3" 2>nul
if errorlevel 1 (
    echo [Weblog] 无法进入脚本旁的 weblog-vue3 目录，请确认项目完整且目录可访问。
    set "result=1"
    goto finish
)
call :launch
set "result=%errorlevel%"
popd

:finish
if "%result%"=="130" set "result=0"
if "%result%"=="-1073741510" set "result=0"
if not "%result%"=="0" (
    echo [Weblog] 未能启动前端。请根据以上提示检查环境，脚本不会安装软件或依赖。
    pause
)
if defined oldCodePage chcp %oldCodePage% >nul
exit /b %result%

:launch
where.exe /q node.exe
if errorlevel 1 (
    echo [Weblog] 找不到 Node.js，请检查 node.exe 是否已加入 PATH。
    exit /b 1
)
where.exe /q npm.cmd
if errorlevel 1 (
    echo [Weblog] 找不到 npm，请检查 npm.cmd 是否已加入 PATH。
    exit /b 1
)
if not exist "package.json" (
    echo [Weblog] 缺少 weblog-vue3\package.json，请检查前端目录。
    exit /b 1
)
if not exist "node_modules\" (
    echo [Weblog] 缺少 weblog-vue3\node_modules，请先确认项目依赖已准备好。
    exit /b 1
)
if not exist "node_modules\vite\package.json" (
    echo [Weblog] node_modules 中缺少本地 Vite 或文件不完整，请检查前端依赖。
    exit /b 1
)
if not exist "index.html" (
    echo [Weblog] 缺少 weblog-vue3\index.html，请检查前端入口文件。
    exit /b 1
)
echo [Weblog] 正在启动前端。请保留服务窗口，按 Ctrl+C 停止服务。
echo [Weblog] 若询问是否终止批处理，请按 Y 并回车。
call npm.cmd --offline run dev:local
exit /b %errorlevel%
