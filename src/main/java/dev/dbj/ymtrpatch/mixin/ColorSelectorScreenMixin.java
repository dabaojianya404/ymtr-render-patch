package dev.dbj.ymtrpatch.mixin;

import dev.dbj.ymtrpatch.PatchConfig;
import dev.dbj.ymtrpatch.RectangleBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 颜色面板分批：第 3 次绘制调用（双层循环体内）。 */
@Mixin(targets = "mtr.screen.WidgetColorSelector$ColorSelectorScreen", remap = false)
public class ColorSelectorScreenMixin {

	@Unique
	private static int ymtrpatch$quads;

	@Inject(
			method = "method_25394(Lnet/minecraft/class_332;IIF)V",
			at = @At(
					value = "INVOKE",
					target = "Lmtr/client/IDrawing;drawRectangle(Lnet/minecraft/class_4588;DDDDI)V",
					ordinal = 2,
					shift = At.Shift.AFTER
			),
			require = 0,
			remap = false
	)
	private void ymtrpatch$flushGradientBatch(CallbackInfo ci) {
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
