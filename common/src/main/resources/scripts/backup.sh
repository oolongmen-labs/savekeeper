#!/bin/sh
# SaveKeeper 专用服务端停机备份脚本。
# 由模组在停机前以脱离进程方式拉起：等待服务端退出 -> 复制存档 -> 重启服务端。
set -u

TASK_FILE="$1"
if [ -z "$TASK_FILE" ] || [ ! -f "$TASK_FILE" ]; then
    echo "[SaveKeeper] 任务文件缺失，退出。"
    exit 1
fi

# 任务文件为 KEY='value' 赋值行，直接 source 读取。
. "$TASK_FILE"

# 等待服务端进程真正退出（按 PID 轮询，最多约 3 分钟后兜底继续）。
# 优先读 /proc 判断进程状态，僵尸进程（Z）视为已退出，避免空等。
wait_for_exit() {
    _pid="$1"
    [ -n "$_pid" ] || return 0
    _n=0
    while [ "$_n" -lt 1800 ]; do
        if [ -d "/proc/$_pid" ]; then
            _st=$(sed -n 's/^[^)]*) \([A-Za-z]\).*/\1/p' "/proc/$_pid/stat" 2>/dev/null)
            [ "$_st" = "Z" ] && return 0
        else
            kill -0 "$_pid" 2>/dev/null || return 0
        fi
        _n=$((_n + 1))
        sleep 0.1
    done
    echo "[SaveKeeper] 等待进程 $_pid 退出超时，继续备份。"
    return 0
}

wait_for_exit "${SERVER_PID:-}"

# 进程退出后稍等，确保文件句柄彻底释放
sleep 1

mkdir -p "$(dirname "$BACKUP_DIR")"
cp -R "$SOURCE_DIR" "$BACKUP_DIR"

# 跳过存档锁，避免恢复备份时残留锁文件
rm -f "$BACKUP_DIR/session.lock"

rm -f "$TASK_FILE" "$(dirname "$TASK_FILE")/.backup-task.bat"

cd "$WORKING_DIR" || exit 1
sh -c "$LAUNCH_COMMAND"
