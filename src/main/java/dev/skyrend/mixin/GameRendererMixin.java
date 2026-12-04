package dev.skyrend.mixin;

import dev.skyrend.client.FirmamentRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void skyrend$fovPunch(Camera camera, float tickDelta, boolean changingFov,
                                  CallbackInfoReturnable<Double> cir) {
        float k = FirmamentRenderer.getShake();
        if (k <= 0.001f) return;
        cir.setReturnValue(cir.getReturnValue() * (1.0 + 0.28 * k));
    }
}
