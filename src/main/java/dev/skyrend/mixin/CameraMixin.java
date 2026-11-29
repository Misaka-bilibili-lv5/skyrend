package dev.skyrend.mixin;

import dev.skyrend.client.FirmamentRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {

    @Inject(method = "getPos", at = @At("RETURN"), cancellable = true)
    private void skyrend$shake(CallbackInfoReturnable<Vec3d> cir) {
        float k = FirmamentRenderer.getShake();
        if (k <= 0.001f) return;
        double t = System.currentTimeMillis() / 1000.0;
        double ox = Math.sin(t * 61.0) * 0.30 * k;
        double oy = Math.sin(t * 47.0) * 0.22 * k;
        double oz = Math.sin(t * 53.0) * 0.30 * k;
        cir.setReturnValue(cir.getReturnValue().add(ox, oy, oz));
    }
}
