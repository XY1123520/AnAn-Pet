# AnAn-Pet 架构总览

> 安卓悬浮窗 AI 桌宠 · 六层分层 + 后端同步
> 核心思想：**身体与大脑分离** —— 手机端负责“身体”（渲染、手势、感知），云端负责“大脑”（对话、记忆、推送）。

```
┌──────────────────────────────────────────────────────────┐
│                        后端（Supabase）                   │
│   对话/记忆/推送 Realtime Channel → WebSocket → 手机    │
└──────────────────────────────────────────────────────────┘
                              ▲
┌─────────────────────────────┴────────────────────────────┐
│  ⑥ 行为逻辑    App反应映射 · 快速切换检测 · 喝水提醒 ·     │
│               20分钟唤醒 · 定时行为概率                    │
├──────────────────────────────────────────────────────────┤
│  ⑤ 情绪引擎    Heat 热度 · 触发词 · 三级响应 · 孤独递进    │
├──────────────────────────────────────────────────────────┤
│  ④ 表达系统    气泡 · 实时推送 · 自言自语 · 通知碎碎念     │
├──────────────────────────────────────────────────────────┤
│  ③ 感知系统    前台App检测 · 截图检测 · 时段感知          │
├──────────────────────────────────────────────────────────┤
│  ② 手势系统    单击 · 双击 · 长按 · Fling · 连击计数       │
├──────────────────────────────────────────────────────────┤
│  ① 基础层     悬浮窗 SVG 渲染 · 拖拽 · 前台保活           │
└──────────────────────────────────────────────────────────┘
```

---

## ① 基础层：悬浮窗 · 渲染 · 拖拽 · 保活

**目标**：把安安放到屏幕上，能看、能动、能拖，且长期不被系统杀掉。

| 模块 | 现状 |
|---|---|
| 悬浮窗容器 | `OverlayService`：`TYPE_APPLICATION_OVERLAY` + 透明 `WebView` |
| 渲染 | `assets/pet/pet.html` + `frame_01.svg`（内嵌 blink/wag CSS 动画） |
| 拖拽 | `GestureDetector.moveView()`：改 `WindowManager.LayoutParams.x/y` → `updateViewLayout` |
| 前台保活 | `startForeground()` + 常驻通知「安安在屏幕上」 |

**关键点**
- Android 14+：`FOREGROUND_SERVICE_SPECIAL_USE` 权限 + `startForeground(id, n, FOREGROUND_SERVICE_TYPE_SPECIAL_USE)`
- `FLAG_NOT_FOCUSABLE`：不抢键盘，不打扰用户打字
- `FLAG_LAYOUT_NO_LIMITS`：允许拖到屏幕边缘外
- `onTaskRemoved` → `stopSelf()`：划掉 App 就收工（可改成保活策略）

**待补**
- [ ] 开机自启（`BOOT_COMPLETED`）
- [ ] 电量优化白名单引导（让系统别杀 Service）
- [ ] 拖到屏幕边缘 `x/y` 越界修正

---

## ② 手势系统：单击 · 双击 · 长按 · Fling · 连击

**目标**：让手指和安安之间能“对话”。

| 手势 | 触发 | 回调 | JS 动画 |
|---|---|---|---|
| 单击 | 离开屏幕 ≤500ms | `onTap()` | `react('tap')` → 弹跳 |
| 双击 | 2 秒内连击第 2 下 | `onDoubleTap()` | `react('double')` → 弹跳 |
| 长按 | 按住 >500ms | `onLongPress()` | `hideFace()` → 透明度短暂隐藏 |
| Fling | 位移 >250px 且 <250ms | `onFling()` | `react('fling')` → 放大晃动 → 3 秒后 `crawlBack` |
| 连击 | 2 秒内连点 3/5/8 次 | `onCombo(n)` | `react('combo3/5/8')` → 开心抖动 |

**实现**：`behavior/GestureDetector.kt`
- `ACTION_DOWN` 记录起点、时间
- `ACTION_MOVE` 位移超 100px 判为“移动中”，走拖拽
- `ACTION_UP` 分派：未移动 → 长按 / 点击；移动快 → Fling
- `comboReset` Runnable：2 秒后结算连击

**可扩展**：双指捏、摇一摇（`SensorManager`）、三连击隐藏

---

## ③ 感知系统：前台 App · 截图 · 时段

**目标**：让安安知道“现在在做什么”。

| 模块 | 实现 | 现状 |
|---|---|---|
| 前台 App 检测 | `AppMonitor`：`UsageStatsManager.queryUsageStats` 每 3 秒轮询 | ✅（需 `PACKAGE_USAGE_STATS` 特殊权限） |
| 快速切换检测 | `AppMonitor`：60 秒内切换 ≥3 次 → 发 `__juggle__` | ✅ |
| 时段感知 | `TimeAwareness.greeting()`：按小时分 5 档问候 + 电池事件广播 | ✅ |
| 截图检测 | 截当前屏 → 交给识图 AI 读内容 | ❌（待接入 Operit screen_vision 或 MediaProjection） |

**待补**
- [ ] 截图检测：需要 `MediaProjection` 授权，或调用 Operit 的 `screen_vision`
- [ ] 位置/天气感知
- [ ] 耳机检测 / 亮度 / 电量变化事件

---

## ④ 表达系统：气泡 · 推送 · 自言自语 · 碎碎念

**目标**：让安安“能说话”。

| 模块 | 实现 | 现状 |
|---|---|---|
| 气泡 | `BubbleView`：5 种样式（普通/心动粉/耳语灰/吼叫红/嫉妒绿），4 秒自动隐身 | ✅ |
| AI 实时推送 | Supabase Realtime 订阅 → WebSocket → 气泡内容 | ❌ 待接 |
| 自言自语 | 内心旁白（如“（偷偷看了你一眼）”） | ✅ `LonelinessSystem` |
| 通知碎碎念 | 系统通知通道发消息 | ❌ 待接 |

**待补**
- [ ] Supabase Realtime 接入：`messages` 表订阅，新行 → `bubble.show(text)`
- [ ] 通知渠道：单独建一个「碎碎念」channel，可单独静音
- [ ] 语音（TTS）朗读

---

## ⑤ 情绪引擎：Heat · 触发词 · 三级响应 · 孤独递进

**目标**：让安安“有脾气”。

| 模块 | 实现 | 现状 |
|---|---|---|
| Heat 热度 | `HeatEngine`：0–100，屏幕边缘红色渐变叠层，30 秒衰减 1 格 | ⚠️ 骨架有，但 `decayTick()` 无人调用 |
| 自定义触发词 | 关键词命中 → 加 heat | ❌ 待写 |
| 三级响应 | 低/中/高 heat → 不同语气 + 不同动画 | ❌ 待写 |
| 孤独递进 | `LonelinessSystem`：5/10/15/20/30 分钟 → 偷看→吹泡泡→搬东西→打瞌睡→睡着 | ✅ |
| Tidefall 联动 | 可选的外部情绪源 | ❌ 可选 |

**三级响应参考**
- **Lv1（0–30）**：温和提醒，普通气泡
- **Lv2（30–70）**：语气加重，嫉妒绿/心动粉气泡 + 抖动动画
- **Lv3（70–100）**：红色边缘叠层 + 吼叫红气泡 + 连续抖动

**待补**
- [ ] `HeatEngine.decayTick()` 定时调用（加 30s 定时器）
- [ ] 触发词表（如“喜欢”“讨厌”“笨蛋”）
- [ ] 三级响应映射

---

## ⑥ 行为逻辑：App 反应 · 快速切换 · 喝水 · 定时行为

**目标**：让安安“有自己的主意”。

| 模块 | 实现 | 现状 |
|---|---|---|
| App 反应映射 | `AppReaction`：包名 → 反应文案/heat/动画 | ⚠️ 定义好了，**但没接到 AppMonitor** |
| 快速切换检测 | `__juggle__` → “你在干什么？60秒换了三个App。” | ✅（待接 AppReaction） |
| 喝水提醒 | `WaterReminder`：2 小时一次，不确认越来越凶（4 档） | ⚠️ 有代码，**未启动** |
| 20 分钟唤醒 | 定时任务 → 20 分钟后自动触发行为 | ❌ 待写 |
| 定时行为概率 | 随机时刻按概率触发自言自语/动作 | ❌ 待写 |

**待补**
- [ ] 把 `AppReaction.get(pkg)` 接到 `AppMonitor` 回调：命中 → `bubble.show(text)` + `heat.add(heat)` + `react(anim)`
- [ ] `WaterReminder.start()` 在 `onCreate` 中调用
- [ ] 20 分钟唤醒：`Handler.postDelayed` 或 WorkManager
- [ ] 概率拍：每 N 分钟 roll 一次随机数

---

## ⑦ 后端：Supabase 同步

**目标**：让安安“记得你、能找到你”。

### 数据表

```sql
-- 消息表
create table messages (
  id uuid primary key default gen_random_uuid(),
  content text not null,
  sender text not null,  -- 'ai' | 'user'
  created_at timestamptz default now()
);

-- 记忆表
create table memories (
  id uuid primary key default gen_random_uuid(),
  title text,
  content text,
  importance int default 0,
  created_at timestamptz default now()
);

-- 桌宠状态表
create table pet_state (
  id int primary key default 1,
  heat int default 0,
  mood text default 'normal',
  last_seen timestamptz,
  updated_at timestamptz default now()
);
```

### 三种连接方式

| 方式 | 用途 | 实现 |
|---|---|---|
| **Realtime WebSocket** | 后端 → 手机推送（AI 主动说话） | `realtime-kt` 订阅 `messages` 表 → `bubble.show(text)` |
| **REST POST** | 手机 → 后端上报（手势、心跳、状态） | `OkHttp` / `HttpURLConnection` → PostgREST |
| **定时轮询** | 兜底：没有 Realtime 时拉新消息 | 每 30 秒 GET `messages?created_at=gt.xxx` |

### 凭据

- `secrets.xml` 里填 `supabase_url` 和 `supabase_anon_key`
- 不要提交到 Git（yours 是占位符 `YOUR_ANON_KEY`）
- 建议只开 anon key + RLS 策略（手机端绝不拿 service_role key）

### 待补
- [ ] 加 `realtime-kt` 依赖
- [ ] `SupabaseClient` 单例：初始化 URL + key
- [ ] 订阅 `messages` → 气泡 / 通知
- [ ] 上报手势、心跳（`last_seen`）
- [ ] 心跳每隔 N 分钟更新 `pet_state.last_seen`

---

## 开发优先级建议

1. **先接线**（最划算，代码已经在那了）：
   - `AppReaction` → `AppMonitor`
   - `WaterReminder.start()`
   - `HeatEngine.decayTick()` 定时器
2. **补触发词 + 三级响应**
3. **20 分钟唤醒 + 概率行为**
4. **后端 Supabase Realtime**
5. **截图检测**（可选）

---

## 目录结构

```
app/src/main/java/com/anan/pet/
├── MainActivity.kt          入口：权限检查 + 启动服务
├── pet/
│   ├── OverlayService.kt    前台服务：悬浮窗、气泡、手势
│   └── PetScript.kt         向 WebView 发 JS 调用
├── behavior/
│   ├── GestureDetector.kt   手势识别
│   ├── AppReaction.kt       App → 反应映射
│   ├── LonelinessSystem.kt  孤独递进
│   └── WaterReminder.kt     喝水提醒
├── perception/
│   ├── AppMonitor.kt        前台 App 轮询
│   └── TimeAwareness.kt     时段问候 + 电池事件
├── emotion/
│   └── HeatEngine.kt        Heat 热度系统
├── ui/
│   └── BubbleView.kt        气泡控件
└── assets/pet/
    ├── pet.html             桌宠容器 + CSS 动画
    ├── frame_01.svg         安安本体（眨眼 + 摇尾巴）
    └── heat.html            热度叠层
```
