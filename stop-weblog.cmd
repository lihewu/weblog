@echo off
setlocal EnableExtensions DisableDelayedExpansion
pushd "%~dp0" || exit /b 1
call start-weblog.cmd stop
set "result=%errorlevel%"
popd
exit /b %result%
