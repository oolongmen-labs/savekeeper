@echo off
rem SaveKeeper 专用服务端停机备份脚本（Windows）。
rem 由模组在停机前拉起：等待服务端退出 -> 复制存档 -> 重启服务端。
setlocal
set TASK_FILE=%1
if not exist "%TASK_FILE%" (
    echo [SaveKeeper] 任务文件缺失，退出。
    exit /b 1
)

rem 注意：任务文件值为单引号包裹；BAT 解析为尽力支持，含空格/引号的复杂启动命令请在外部脚本维护。
for /f "usebackq tokens=1,* delims==" %%A in (`type "%TASK_FILE%"`) do set "%%A=%%~B"

timeout /t 3 /nobreak >nul

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"
xcopy /E /I /Y /Q "%SOURCE_DIR%" "%BACKUP_DIR%" >nul

del "%TASK_FILE%"

cd /d "%WORKING_DIR%"
%LAUNCH_COMMAND%
endlocal
