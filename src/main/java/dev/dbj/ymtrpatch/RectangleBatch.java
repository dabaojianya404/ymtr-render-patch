package dev.dbj.ymtrpatch;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 结束并重开当前批次。 */
public final class RectangleBatch {

	private static final Logger LOGGER = LoggerFactory.getLogger("ymtr_render_patch");
	private static boolean firstFlushLogged;

	private RectangleBatch() {
	}

	public static void flushAndRestart() {
		final Tesselator tesselator = Tesselator.getInstance();
		final BufferBuilder builder = tesselator.getBuilder();

		// 提交当前批次
		tesselator.end();

		// 与 YMTR 的 beginDrawingRectangle 一致
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

		if (!firstFlushLogged) {
			firstFlushLogged = true;
			LOGGER.info("[YMTR Patch] 已生效：首次分批提交完成（阈值 {} 个四边形）", PatchConfig.flushEveryQuads);
		}
	}
}
