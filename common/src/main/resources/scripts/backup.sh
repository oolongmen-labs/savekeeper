#!/bin/sh
# SaveKeeper 专用服务端停机备份脚本。
# 由模组在停机前以脱离进程方式拉起：等待服务端退出 -> 复制存档 -> 重启服务端。
set -u

TASK_FILE="$1"
if [ -z "$TASK_FILE" ] || [ ! -f "$TASK_FILE" ]; then
    echo "[SaveKeeper] 任务文件缺失，退出。"
    exit 1
fi

# 读取任务文件（KEY=VALUE），忽略注释与空行
eval "$(sed -e 's/^[[:space:]]*#.*//' -e '/^[[:space:]]*$/d' "$TASK_FILE")"

# 保守等待服务端进程退出、释放世界文件句柄
sleep 3

mkdir -p "$(dirname "$BACKUP_DIR")"
cp -R "$SOURCE_DIR" "$BACKUP_DIR"

rm -f "$TASK_FILE"

cd "$WORKING_DIR" || exit 1
sh -c "$LAUNCH_COMMAND"
