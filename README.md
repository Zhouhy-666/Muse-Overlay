# Muse-Overlay

在支持 Android `showAssist()` 的手机上，用实体电源键唤起系统默认的 Muse 语音助理浮窗。

当前方案版本为 2.8，适配 OPPO Find X7（PHZ110，ColorOS 17）。它不需要 Root、Shizuku、无障碍权限、录音权限或联网权限。

## 功能

- 亮屏解锁时，长按电源键约 1 秒后松手，唤起 Muse 语音浮窗
- Muse 浮窗显示在当前应用上方，结束后返回原页面
- 支持拔掉 USB 线后继续使用
- 提供手机端设置页、快捷设置磁贴和恢复命令说明
- 启动监听时会为 Muse 设置系统空闲白名单、活跃待机桶和后台运行策略
- 不使用定时心跳，不常驻唤醒 Muse

## 安装

### 直接安装 APK

下载仓库中的 `Muse-Overlay/MuseBridge.apk`，在手机上安装。若系统阻止安装，请临时允许对应文件管理器安装未知应用。

安装后将 Muse 设置为系统默认数字助理，并关闭其他助手的电源键唤醒入口，避免多个助手同时响应。

### 使用 Mac 管理脚本

将手机通过 USB 连接到已安装 Homebrew ADB 的 Mac，确认手机已允许这台电脑进行 USB 调试，然后双击：

```text
Muse-Overlay/管理电源键.command
```

选择 `4` 会覆盖安装 APK、更新监听脚本并启动监听。

## 启动监听

安装完成后，在终端执行：

```sh
adb shell sh /data/local/tmp/muse-overlay.sh start
```

看到 `已启动` 后可以拔掉 USB 线。启动时脚本会重复应用 Muse 的后台策略。查看状态：

```sh
adb shell sh /data/local/tmp/muse-overlay.sh status
```

停止监听：

```sh
adb shell sh /data/local/tmp/muse-overlay.sh stop
```

## 手机重启后恢复

当前监听器运行在 ADB shell 进程中，手机重启后不会自动恢复。恢复步骤如下：

1. 打开开发者选项和 USB 调试
2. 通过 USB 连接已授权的电脑
3. 解锁手机并确认 USB 调试授权
4. 执行下面的命令

```sh
adb shell sh /data/local/tmp/muse-overlay.sh start
```

5. 看到 `已启动` 后即可拔线

关闭开发者选项或 USB 调试会停止或破坏 ADB 监听。免 Root 条件下，普通应用无法稳定接收实体电源键事件，因此无法在关闭开发者选项后继续保证该功能。

## 耗电与性能

- 手机端脚本阻塞等待电源键设备事件，不轮询屏幕，不持续读取系统日志
- 没有定时心跳，不会周期性启动 Muse，也不会制造预热闪屏
- 空闲时不会调用 Muse，不申请联网、录音或无障碍权限
- 监听进程空闲 CPU 占用很低，主要消耗是一个等待输入事件的 shell 进程
- 真正触发时会在约 250 ms 后启动透明桥接 Activity，再请求系统显示 Muse 浮窗。1.5 秒未检测到语音会话时会补发一次启动 Intent

ColorOS 可能在 Muse 长时间未使用后对其语音会话服务执行 Fast Freeze。此时首次唤起可能额外延迟约 3 秒。当前免 Root 方案无法通过普通应用权限永久关闭这一系统冻结。已执行过一次 `cmd package compile -m speed -f com.facebook.aura` AOT 编译，但实测仍会出现约 3 秒解冻延迟。

## 已知限制

- 手机重启后需要重新执行 ADB 恢复命令
- 关闭开发者选项或 USB 调试后无法保证监听继续工作
- 锁屏状态下默认不触发，避免在锁屏界面意外开启助理
- 长按时间过长仍可能被系统识别为关机菜单
- Muse 的登录状态、后台弹出权限和系统默认助理设置会影响最终结果

## 项目文件

```text
Muse-Overlay/
├── MuseBridge.apk          已构建 APK
├── muse-overlay.sh         ADB shell 监听脚本
├── 管理电源键.command       Mac 管理脚本
├── 使用说明.md              手机端详细说明
└── 源码/                    Android 源码和构建脚本
```

## 构建

需要 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.1：

```sh
export JAVA_HOME=/path/to/jdk-17
export BT=/path/to/android-sdk/build-tools/35.0.1
export SDK_JAR=/path/to/android-sdk/platforms/android-35/android.jar
export KEY_DIR=$HOME/.musebridge
bash 源码/make.sh
```

签名材料只保存在本机 `KEY_DIR` 中，不应提交到仓库。
