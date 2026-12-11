package dev.dbj.ymtrpatch.mixin;

import dev.dbj.ymtrpatch.PatchConfig;
import dev.dbj.ymtrpatch.RectangleBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 地图分批：注入 render 的单次绘制调用之后。 */
@Mixin(targets = "mtr.screen.WidgetMap", remap = false)
public class WidgetMapMixin {

	@Unique
	private static int ymtrpatch$quads;

	@Inject(
			method = "method_25394(Lnet/minecraft/class_332;IIF)V",
			at = @At(
					value = "INVOKE",
					target = "Lmtr/screen/WidgetMap;drawRectangleFromWorldCoords(Lnet/minecraft/class_287;DDDDI)V",
					shift = At.Shift.AFTER
			),
			require = 0,
			remap = false
	)
	private void ymtrpatch$flushMapBatch(CallbackInfo ci) {
		if (!PatchConfig.enabled) {
			return;
		}
		if (++ymtrpatch$quads < PatchConfig.flushEveryQuads) {
			return;
		}
		ymtrpatch$quads = 0;
		RectangleBatch.flushAndRestart();
	}
}
