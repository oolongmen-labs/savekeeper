@echo off
rem SaveKeeper 专用服务端停机备份脚本（Windows）。
rem 由模组在停机前拉起：等待服务端退出 -> 复制存档 -> 重启服务端。
setlocal
set TASK_FILE=%1
if not exist "%TASK_FILE%" (
    echo [SaveKeeper] 任务文件缺失，退出。
    exit /b 1
)

rem 任务文件为 set "KEY=value" 行，直接 call 载入变量
call "%TASK_FILE%"

rem 等待服务端进程真正退出（轮询 PID，最多约 180 秒后兜底继续）
set /a WAIT_COUNT=0
:wait_loop
if defined SERVER_PID (
    tasklist /FI "PID eq %SERVER_PID%" 2>nul | find "%SERVER_PID%" >nul
    if not errorlevel 1 (
        set /a WAIT_COUNT+=1
        if %WAIT_COUNT% GEQ 180 (
            echo [SaveKeeper] 等待进程 %SERVER_PID% 退出超时，继续备份。
        ) else (
            timeout /t 1 /nobreak >nul
            goto wait_loop
        )
    )
)

timeout /t 1 /nobreak >nul

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"
xcopy /E /I /Y /Q "%SOURCE_DIR%" "%BACKUP_DIR%" >nul

rem 跳过存档锁，避免恢复备份时残留锁文件
if exist "%BACKUP_DIR%\session.lock" del /f /q "%BACKUP_DIR%\session.lock"

del /f /q "%TASK_FILE%" 2>nul
del /f /q "%~dp1.backup-task.sh" 2>nul

cd /d "%WORKING_DIR%"
%LAUNCH_COMMAND%
endlocal
