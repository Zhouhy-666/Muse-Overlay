#!/system/bin/sh
p=/data/local/tmp/muse-overlay.sh
running() {
  id=$(cat "$p.pid" 2>/dev/null) || return 1
  case "$id" in ''|*[!0-9]*) return 1;; esac
  [ "$id" -gt 1 ] && [ "$(ps -o ARGS -p "$id" | tail -1)" = "sh $p run" ]
}
apply_muse_policy() {
  cmd deviceidle whitelist +com.facebook.aura >/dev/null 2>&1 || true
  cmd activity set-standby-bucket --user 0 com.facebook.aura active >/dev/null 2>&1 || true
  cmd appops set com.facebook.aura RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1 || true
}
case "$1" in
start)
  apply_muse_policy
  if running; then echo "已启动"; exit 0; fi
  setsid sh "$p" run </dev/null >/dev/null 2>&1 &
  sleep 1
  running && echo "已启动" || exit 1
  exit 0 ;;
stop)
  if running; then /system/bin/kill -15 "-$id" || exit 1; fi
  echo "已停止"; exit 0 ;;
status) running && echo "运行中" || echo "未运行"; exit 0 ;;
run) umask 077; echo $$ > "$p.pid" || exit 1 ;;
*) exit 1 ;;
esac
# Discover the PMIC key device on each boot. Never monitor the touchscreen.
dev=$(getevent -pl 2>/dev/null | awk '/add device/{d=$NF; ok=0} /name:.*"mtk-pmic-keys"/{ok=1} ok && /KEY_POWER/{print d;exit}')
case "$dev" in /dev/input/event[0-9]*) ;; *) exit 2;; esac
trigger() {
  # Require a fully awake, unlocked display and the active Muse voice service.
  dumpsys window policy | awk '
    $1=="showing=false" { unlocked=1 }
    $1=="screenState=SCREEN_STATE_ON" { lit=1 }
    $1=="interactiveState=INTERACTIVE_STATE_AWAKE" { awake=1 }
    END { exit !(unlocked && lit && awake) }
  ' || return
  session=$(dumpsys voiceinteraction | awk '
    $1=="mComponent=com.facebook.aura/.assist.HatchVoiceInteractionService" { muse=1 }
    $1=="mShown=true" { shown=1 }
    END { if(muse) print shown ? "shown" : "idle" }
  ')
  case "$session" in
    idle) ;;
    shown)
      # Back sometimes leaves Muse's voice session open without its window.
      focus=$(dumpsys window displays | grep 'mCurrentFocus=')
      case "$focus" in ''|*HatchAssistOverlayActivity*|*NotificationShade*|*GlobalActions*|*com.android.systemui*|*mCurrentFocus=null*) return;; esac
      # The broadcast already waits for completion. No extra sleep.
      am broadcast --user 0 -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null
      ;;
    *) return ;;
  esac
  am start -f 0x10010000 -n local.musebridge/.Invoke >/dev/null
  # If the voice session is still absent after 1.5 seconds, deliver one more
  # launch intent. Invoke handles this as a fresh request without extra polling.
  sleep 1.5
  shown=$(dumpsys voiceinteraction | awk '$1=="mShown=true" {print "yes";exit}')
  [ "$shown" = yes ] || am start -f 0x10010000 -n local.musebridge/.Invoke >/dev/null 2>&1
}
# Block indefinitely until KEY_POWER down. Only arm a timer during a press.
# If Android closes the input stream, reopen it. No periodic polling.
while :; do
getevent -qt "$dev" | while IFS= read -r line; do
  case "$line" in *"0001 0074 00000001") ;; *) continue;; esac
  # Ignore the sync packet. Cancel as soon as the power key is released.
  while :; do
    IFS= read -r -t 0.25 line
    rc=$?
    if [ "$rc" -gt 128 ]; then trigger; break; fi
    [ "$rc" = 0 ] || break 2
    case "$line" in *"0001 0074 00000000"|*"0001 0073 00000001") break;; esac
  done
done
  sleep 4
  [ -c "$dev" ] || exit 2
done
