**The English version introduction is located below the Chinese version*

# YMTR Render Batch Patch

针对 **YMTR（Yomi's Minecraft Transit Railway）1.20.1-3.6.6.x** 的客户端补丁模组，
同时可用于解决**大多数 AMD 显卡上的界面丢失问题**。

把铁路仪表板与颜色选择器中「一次提交几十万个四边形」的立即模式绘制拆成多次小批次提交，
用于规避 Radeon（RX 6750 GRE / 7650 GRE / 9060 XT 等）在超大批次上出现的渲染失效
（字体消失、HUD/模型不渲染、黑屏）。

**不改变任何画面内容**，只改变 draw call 的切分方式。

**适用范围**：实测遇到的大多数 AMD 显卡界面丢失问题（字体消失、按钮/图标/模型不渲染、界面黑屏等）都可以用本模组解决。
这类界面丢失通常由单次超大四边形批次触发，把一次超大提交拆成多次小批次提交即可恢复显示。

**前置依赖**：自 1.1 起，已从 `fabric.mod.json` 的 `depends` 中移除对 YMTR（`mtr`）的强制依赖，
本模组可以独立安装并正常加载。针对 YMTR 铁路仪表板与颜色选择器的分批逻辑需要已安装
**YMTR（Yomi's Minecraft Transit Railway，mod id `mtr`，1.20.1-3.6.6.x）** 才会生效；
**不需要 Fabric API**，也不需要修改任何 YMTR 文件。

---

## 1. 核心功能

| 目标类                                                  | 方法                                  | 作用                               |
| ---------------------------------------------------- | ----------------------------------- | -------------------------------- |
| `mtr.screen.WidgetMap`                               | `render(GuiGraphics,int,int,float)` | 铁路地图逐方块绘制循环，每 4096 个四边形强制结束并重开批次 |
| `mtr.screen.WidgetColorSelector$ColorSelectorScreen` | `render(GuiGraphics,int,int,float)` | 饱和度/亮度面板逐像素绘制循环，同样分批             |

原版行为：整个地图 ≈ 36 万个四边形 / 146 万顶点 / 23 MB 顶点数据，**一次** `tesselator.end()` 提交。
补丁后：同样的顶点、同样的顺序，但每 4096 个四边形提交一次（约 88 次 draw call）。

---

## 2. 原理与注入点

### 2.1 为什么用 intermediary 名称

YMTR 发布 jar 里的类名是 Fabric intermediary：

```
mtr.screen.WidgetMap#method_25394(Lnet/minecraft/class_332;IIF)V      // render(GuiGraphics,int,int,float)
  private void drawRectangleFromWorldCoords(Lnet/minecraft/class_287;DDDDI)V   // class_287 = BufferBuilder
```

补丁用 `@Mixin(targets = "mtr.screen.WidgetMap", remap = false)` + intermediary 描述符定位，
**不需要把 YMTR 加进编译期依赖**，也不会因为 Yarn/Mojmap 命名差异而匹配失败。

### 2.2 注入位置

`WidgetMap#render` 中 `drawRectangleFromWorldCoords(BufferBuilder,double,double,double,double,int)`
**只出现一次**（3.6.6.1 字节码 offset 402，位于地图双层循环体内），所以可以安全地
`@At(value="INVOKE", shift=AFTER)` 单点注入。

颜色选择器的 `IDrawing.drawRectangle(VertexConsumer,double,double,double,double,int)`
在 `render` 中出现 8 次，第 3 次（`ordinal = 2`）才是双层循环体。这个定位是版本相关的，
因此设了 `require = 0`：匹配失败只会在日志里留一条 Mixin 警告，不会崩游戏。

### 2.3 flush 做了什么

```java
Tesselator tesselator = Tesselator.getInstance();
BufferBuilder builder = tesselator.getBuilder();

tesselator.end();                                        // 提交当前批次
RenderSystem.setShader(GameRenderer::getPositionColorShader);
builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);  // 重开同格式批次
```

这和 YMTR 自己在 `render` 末尾做的事完全一致，只是提前发生。

---

## 3. 文件清单

```
ymtr-render-patch/
├── build.gradle                    # Loom 1.5.7 + Mojang 官方映射 + Java 17
├── gradle.properties
├── settings.gradle
├── gradlew / gradlew.bat / gradle/wrapper/   # 固定 Gradle 8.8
└── src/main/
    ├── java/dev/dbj/ymtrpatch/
    │   ├── YmtrRenderPatch.java        # ClientModInitializer，加载配置
    │   ├── PatchConfig.java            # config/ymtrpatch.json
    │   ├── RectangleBatch.java         # 核心 flush 逻辑
    │   └── mixin/
    │       ├── WidgetMapMixin.java
    │       └── ColorSelectorScreenMixin.java
    └── resources/
        ├── fabric.mod.json
        └── ymtrpatch.mixins.json
```

---

## 4. 构建

### 前置

- JDK 17
- 能访问 `maven.fabricmc.net` 与 `services.gradle.org`
- 首次构建会下载 Minecraft 1.20.1、映射与 Loom，约 300–600 MB，耗时取决于网络

产物：`build/libs/ymtr-render-patch-1.x.jar`

> 只需要这一个 jar。`-sources.jar` 不用装。

### 关于注解处理器

`build.gradle` 里排除了 `net.fabricmc:sponge-mixin` 这个注解处理器：

```gradle
configurations.annotationProcessor {
    exclude group: "net.fabricmc", module: "sponge-mixin"
}
```

原因：Mixin 的 AP 会强制校验「`@Mixin` 的 target 类必须在编译期 classpath 上」，
而本补丁刻意不依赖 YMTR jar（用 intermediary 名称 + `remap = false`）。
排除后不会生成 refmap，但 `remap = false` 的注入本来就不需要 refmap。

---

## 5. 安装

1. 把 `ymtr-render-patch-1.1.jar` 放进 `D:\hmcl\.minecraft\versions\1.20.1chezhu\mods\`
2. 启动游戏，进入世界
3. 打开铁路仪表板（或打开出现界面丢失的界面）

YMTR **不是必需前置**（1.1 起）；若要通过本模组修复 YMTR 仪表板/颜色选择器的显示问题，仍需已安装 YMTR。
**不需要** Fabric API，也**不需要**改任何 YMTR 文件。

---

## 6. 配置

首次启动会生成 `config/ymtrpatch.json`：

```json
{
  "enabled": true,
  "flushEveryQuads": 4096
}
```

| 字段                | 说明                                                                                  |
| ----------------- | ----------------------------------------------------------------------------------- |
| `enabled`         | 总开关。`false` 等价于没装                                                                   |
| `flushEveryQuads` | 每多少个四边形提交一次。默认 4096（≈262 KB/批）。**这是实验旋钮**：调到 `100000000` 可复现原版行为，调到 `512` 可测试更激进的切分 |

修改后需重启游戏。

---

## 7. 验证补丁是否生效

启动日志里应出现：

```
[YMTR Patch] enabled=true, flushEveryQuads=4096
[YMTR Patch] 已加载。目标：mtr.screen.WidgetMap / WidgetColorSelector$ColorSelectorScreen
```

打开仪表板后应出现**一次**：

```
[YMTR Patch] 已生效：首次分批提交完成（阈值 4096 个四边形）
```

如果没有最后这条，说明注入没命中。此时日志里会有 Mixin 的 `Injection failure` 警告
（因为设了 `require = 0`，不会崩游戏），请把日志发我。

---

# YMTR Render Batch Patch (English)

A client-side patch mod for **YMTR (Yomi's Minecraft Transit Railway) 1.20.1-3.6.6.x**,
and it can also solve **most interface-loss issues on AMD graphics cards**.

It splits the immediate-mode drawing in the railway dashboard and the color selector — which submits
several hundred thousand quads in a single call — into many smaller batch submissions. This works
around the rendering failures (vanishing font, HUD and models not rendering, black screen) that
Radeon GPUs (RX 6750 GRE / 7650 GRE / 9060 XT and similar) exhibit on oversized batches.

**No visual content is changed** — only the way draw calls are split.

**Scope**: in our testing, most AMD interface-loss issues (vanishing font, buttons/icons/models not
rendering, black screens, etc.) can be solved with this mod. Such failures are usually triggered by a
single oversized quad batch, and splitting that submission into several smaller batches restores
rendering.

**Prerequisite**: since 1.1, the hard dependency on YMTR (`mtr`) has been removed from `depends` in
`fabric.mod.json`, so this mod can be installed standalone and loads normally. The batching logic for
the YMTR railway dashboard and color selector still needs **YMTR (Yomi's Minecraft Transit Railway,
mod id `mtr`, 1.20.1-3.6.6.x)** installed to take effect. **Fabric API is not required**, and no
YMTR files need to be modified.

---

## 1. Core Functionality

| Target class                                         | Method                              | Effect                                                                            |
| ---------------------------------------------------- | ----------------------------------- | --------------------------------------------------------------------------------- |
| `mtr.screen.WidgetMap`                               | `render(GuiGraphics,int,int,float)` | The map's per-block drawing loop; forces a batch end-and-restart every 4096 quads |
| `mtr.screen.WidgetColorSelector$ColorSelectorScreen` | `render(GuiGraphics,int,int,float)` | The saturation/brightness panel's per-pixel drawing loop; batched the same way    |

Vanilla behaviour: the whole map is ≈ 360,000 quads / 1.46 million vertices / 23 MB of vertex data,
submitted in **one** `tesselator.end()` call.
After the patch: identical vertices in identical order, but submitted every 4096 quads (about 88 draw calls).

---

## 2. How It Works and Where It Injects

### 2.1 Why intermediary names are used

Class names inside the published YMTR jar are Fabric intermediary:

```
mtr.screen.WidgetMap#method_25394(Lnet/minecraft/class_332;IIF)V      // render(GuiGraphics,int,int,float)
  private void drawRectangleFromWorldCoords(Lnet/minecraft/class_287;DDDDI)V   // class_287 = BufferBuilder
```

The patch locates its targets with `@Mixin(targets = "mtr.screen.WidgetMap", remap = false)` plus
intermediary descriptors. It does **not** require YMTR on the compile-time classpath, and it will not
fail to match because of Yarn/Mojmap naming differences.

### 2.2 Injection position

Inside `WidgetMap#render`, `drawRectangleFromWorldCoords(BufferBuilder,double,double,double,double,int)`
appears **exactly once** (bytecode offset 402 in 3.6.6.1, inside the map's nested loop), so a
single-point `@At(value="INVOKE", shift=AFTER)` injection is safe.

In the color selector, `IDrawing.drawRectangle(VertexConsumer,double,double,double,double,int)`
appears 8 times in `render`; only the 3rd occurrence (`ordinal = 2`) sits inside the nested loop.
That anchor is version-dependent, hence `require = 0`: if it fails to match, the game only logs a
Mixin warning instead of crashing.

### 2.3 What the flush does

```java
Tesselator tesselator = Tesselator.getInstance();
BufferBuilder builder = tesselator.getBuilder();

tesselator.end();                                        // submit the current batch
RenderSystem.setShader(GameRenderer::getPositionColorShader);
builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);  // restart a batch of the same format
```

This is exactly what YMTR itself does at the end of `render`, only executed earlier.

---

## 3. File Layout

```
ymtr-render-patch/
├── build.gradle                    # Loom 1.5.7 + official Mojang mappings + Java 17
├── gradle.properties
├── settings.gradle
├── gradlew / gradlew.bat / gradle/wrapper/   # pinned to Gradle 8.8
└── src/main/
    ├── java/dev/dbj/ymtrpatch/
    │   ├── YmtrRenderPatch.java        # ClientModInitializer, loads the config
    │   ├── PatchConfig.java            # config/ymtrpatch.json
    │   ├── RectangleBatch.java         # core flush logic
    │   └── mixin/
    │       ├── WidgetMapMixin.java
    │       └── ColorSelectorScreenMixin.java
    └── resources/
        ├── fabric.mod.json
        └── ymtrpatch.mixins.json
```

---

## 4. Building

### Prerequisites

- JDK 17
- Network access to `maven.fabricmc.net` and `services.gradle.org`
- The first build downloads Minecraft 1.20.1, the mappings and Loom — roughly 300–600 MB, depending on your network

Output: `build/libs/ymtr-render-patch-1.x.jar`

> Only this jar is needed. Do not install the `-sources.jar`.

### About the annotation processor

`build.gradle` excludes the `net.fabricmc:sponge-mixin` annotation processor:

```gradle
configurations.annotationProcessor {
    exclude group: "net.fabricmc", module: "sponge-mixin"
}
```

Reason: Mixin's annotation processor enforces that the `@Mixin` target class must be present on the
compile-time classpath, while this patch deliberately does not depend on the YMTR jar (intermediary
names plus `remap = false`). Excluding it means no refmap is generated, but `remap = false`
injections do not need a refmap in the first place.

---

## 5. Installation

1. Put `ymtr-render-patch-1.1.jar` into `D:\hmcl\.minecraft\versions\1.20.1chezhu\mods\`
2. Launch the game and enter a world
3. Open the railway dashboard (or any screen suffering from interface loss)

YMTR **is no longer a required prerequisite** (since 1.1); to fix the YMTR dashboard / color
selector with this mod, YMTR still needs to be installed. Fabric API is **not** required, and **no**
YMTR files need to be modified.

---

## 6. Configuration

On first launch the mod creates `config/ymtrpatch.json`:

```json
{
  "enabled": true,
  "flushEveryQuads": 4096
}
```

| Field             | Description                                                                                                                                                                                                            |
| ----------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `enabled`         | Master switch. `false` is equivalent to not having the mod installed                                                                                                                                                   |
| `flushEveryQuads` | How many quads to accumulate before submitting. Default 4096 (≈262 KB per batch). **This is the experiment knob**: set it to `100000000` to reproduce vanilla behaviour, or to `512` to test more aggressive splitting |

Restart the game after changing it.

---

## 7. Verifying That the Patch Is Active

The startup log should contain:

```
[YMTR Patch] enabled=true, flushEveryQuads=4096
[YMTR Patch] 已加载。目标：mtr.screen.WidgetMap / WidgetColorSelector$ColorSelectorScreen
```

After opening the dashboard, this should appear **once**:

```
[YMTR Patch] 已生效：首次分批提交完成（阈值 4096 个四边形）
```

If the last line never appears, the injection did not match. In that case the log will contain a
Mixin `Injection failure` warning (`require = 0` keeps the game from crashing) — please send the log.
