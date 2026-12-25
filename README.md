**English version below / 英文版见下方**

# YMTR Render Batch Patch

适用于 Minecraft 1.20.1 的客户端 Fabric 补丁模组，针对 **YMTR（Yomi's Minecraft Transit Railway）1.20.1-3.6.6.x**。

把 YMTR 铁路仪表板与颜色选择器中一次提交的超大立即模式批次拆成多次小批次提交，规避部分 AMD Radeon 显卡在超大批次上出现的渲染失效：字体消失、HUD 与模型不渲染、黑屏。

不改变任何画面内容，只改变 draw call 的切分方式。

## 特性

- 修复 YMTR 铁路仪表板单次提交几十万个四边形（整张地图约 36 万个四边形 / 23 MB 顶点数据）的问题：改为每 4,096 个四边形提交一次（约 88 次 draw call），顶点、顺序与颜色完全不变。
- 对 YMTR 颜色选择器应用同样的分批处理。
- 对大多数由超大四边形批次引起的 AMD 界面丢失问题（字体、按钮、图标或模型不显示，界面空白或黑屏）同样有效。
- 不需要 Fabric API，不修改任何 YMTR 文件。

## 环境要求

- Minecraft **1.20.1**
- Fabric Loader **0.15.0** 及以上
- 仅客户端；服务端无需安装，不影响其他玩家
- YMTR（`mtr`，1.20.1-3.6.6.x）为**可选前置**：仅 YMTR 相关修复需要它；未安装时模组正常加载，但不会产生效果

## 安装

1. 下载 `ymtr-render-patch-1.1.jar`
2. 放入 `.minecraft/mods` 文件夹
3. 启动游戏

## 配置

首次启动会生成 `config/ymtrpatch.json`：

```json
{
  "enabled": true,
  "flushEveryQuads": 4096
}
```

| 字段 | 说明 |
| --- | --- |
| `enabled` | 总开关。`false` 等同于未安装 |
| `flushEveryQuads` | 每累计多少个四边形提交一次。默认 `4096`；设为 `100000000` 可恢复原版行为，设为 `512` 可测试更激进的分批 |

修改后需重启游戏。

## 工作原理

在铁路仪表板与颜色选择器的绘制循环中，模组每累计 4,096 个四边形就结束当前批次，并以相同格式重新开始：

```java
tesselator.end();
RenderSystem.setShader(GameRenderer::getPositionColorShader);
builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
```

顶点数据、绘制顺序与颜色均不变，因此画面结果与原版一致。

## 注意事项

- 属于规避措施，不修复驱动本身。若问题源自驱动，更新驱动后可能不再需要本模组。
- 仅支持 Minecraft 1.20.1 + Fabric。
- 只作用于 YMTR 相关界面与超大批次界面渲染，不是通用性能优化模组。
- 颜色选择器的注入与 YMTR 版本相关；若 YMTR 更新导致匹配失败，模组只会在日志中留下警告并退回原版行为。

---

# YMTR Render Batch Patch (English)

A client-side Fabric patch mod for Minecraft 1.20.1, targeting **YMTR (Yomi's Minecraft Transit Railway) 1.20.1-3.6.6.x**.

It splits the oversized immediate-mode batches of YMTR's railway dashboard and color selector into many smaller submissions, working around the rendering failures that some AMD Radeon GPUs exhibit on very large batches: vanishing fonts, unrendered HUD and models, black screens.

No visual content is changed — only how draw calls are split.

## Features

- Fixes the YMTR railway dashboard submitting hundreds of thousands of quads in a single batch (about 360,000 quads / 23 MB of vertex data): it now submits every 4,096 quads (about 88 draw calls), with identical vertices, order, and colors.
- Applies the same batching to the YMTR color selector.
- Also helps with most AMD interface-loss issues (missing fonts, buttons, icons, or models; blank or black screens) caused by oversized quad batches.
- No Fabric API required; no YMTR files modified.

## Requirements

- Minecraft **1.20.1**
- Fabric Loader **0.15.0** or newer
- Client-side only; not needed on servers and does not affect other players
- YMTR (`mtr`, 1.20.1-3.6.6.x) is an **optional** dependency: only needed for the YMTR-specific fixes; without it the mod loads normally and has no effect

## Installation

1. Download `ymtr-render-patch-1.1.jar`
2. Put it into your `.minecraft/mods` folder
3. Launch the game

## Configuration

On first launch the mod creates `config/ymtrpatch.json`:

```json
{
  "enabled": true,
  "flushEveryQuads": 4096
}
```

| Field | Description |
| --- | --- |
| `enabled` | Master switch. `false` is the same as not having the mod installed |
| `flushEveryQuads` | Quads accumulated before a batch is submitted. Default `4096`; set to `100000000` to reproduce vanilla behaviour, or `512` for more aggressive splitting |

Restart the game after editing.

## How It Works

In the draw loops of the railway dashboard and color selector, the mod ends the current batch every 4,096 quads and restarts one in the same format:

```java
tesselator.end();
RenderSystem.setShader(GameRenderer::getPositionColorShader);
builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
```

Vertex data, draw order, and colors are unchanged, so the result is identical to vanilla.

## Notes

- A workaround, not a driver fix. If the issue comes from the driver itself, a driver update may make this mod unnecessary.
- Supports Minecraft 1.20.1 + Fabric only.
- Only affects the YMTR screens and oversized-batch UI rendering; it is not a general performance mod.
- The color selector hook is version-sensitive; if a YMTR update breaks it, the mod only logs a warning and falls back to vanilla behaviour.
