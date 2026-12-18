# AnAn-Pet 🐾

可爱系 Android 悬浮窗 AI 桌宠，大脑与身体分离架构。

- 悬浮窗 SVG 渲染 + 拖拽 + 前台保活
- 手势系统（单击/双击/长按/Fling/连击）
- 感知系统（前台 App 检测 / 截图检测 / 时段感知）
- 表达系统（气泡 / AI 实时推送 / 自言自语 / 通知碎碎念）
- 情绪引擎（Heat 系统 / 触发词 / 孤独递进）
- 行为逻辑（App 反应映射 / 喝水提醒 / 定时行为）
- 后端同步（Supabase Realtime）

## 快速开始

1. 克隆仓库
2. 在 `app/src/main/res/values/secrets.xml` 填入 Supabase URL 和 anon key
3. SVG 帧图放入 `app/src/main/assets/pet/`
4. Android Studio 打开连接设备 Run

## 所需权限

`SYSTEM_ALERT_WINDOW` · `FOREGROUND_SERVICE` · `PACKAGE_USAGE_STATS` · `POST_NOTIFICATIONS` · `INTERNET` · `VIBRATE`

## 架构参考

蓝图来自 [AI-Live-Overflow](https://github.com/Vael-KY/AI-Live-Overflow)，协议 CC BY-NC-SA 4.0。
