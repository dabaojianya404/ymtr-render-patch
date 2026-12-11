package dev.dbj.ymtrpatch;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class YmtrRenderPatch implements ClientModInitializer {

	public static final Logger LOGGER = LoggerFactory.getLogger("ymtr_render_patch");

	@Override
	public void onInitializeClient() {
		PatchConfig.load(LOGGER);
		LOGGER.info("[YMTR Patch] 已加载。目标：mtr.screen.WidgetMap / WidgetColorSelector$ColorSelectorScreen");
	}
}
