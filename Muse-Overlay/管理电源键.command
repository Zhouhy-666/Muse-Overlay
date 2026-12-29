#!/bin/zsh
set -eu
cd "${0:A:h}"
export PATH="/opt/homebrew/bin:$PATH"
p=/data/local/tmp/muse-overlay.sh
echo '1 启动电源键浮窗（重启手机后使用）'
echo '2 停止电源键浮窗'
echo '3 查看运行状态'
echo '4 重新安装工具和脚本'
choice=${1:-}
if [[ -z "$choice" ]]; then read "choice?输入数字后回车 > "; fi
adb get-state
case "$choice" in
1) adb shell sh "$p" start ;;
2) adb shell sh "$p" stop ;;
3) adb shell sh "$p" status ;;
4) adb install --no-incremental -r MuseBridge.apk
   if adb shell test -f "$p"; then adb shell sh "$p" stop; fi
   adb push muse-overlay.sh "$p.new"
   adb shell chmod 700 "$p.new"
   adb shell mv "$p.new" "$p"
   adb shell sh "$p" start ;;
*) echo '未执行操作' ;;
esac
