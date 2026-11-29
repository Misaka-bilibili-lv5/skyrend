package dev.skyrend.mixin;

import dev.skyrend.client.FirmamentRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public class ClientWorldMixin {

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void skyrend$darkenSky(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Vec3d> cir) {
        float k = FirmamentRenderer.getSkyDarken();
        if (k <= 0.01f) return;
        Vec3d orig = cir.getReturnValue();
        Vec3d target = new Vec3d(0.055, 0.015, 0.100);
        cir.setReturnValue(orig.multiply(1.0 - k).add(target.multiply(k)));
    }
}
