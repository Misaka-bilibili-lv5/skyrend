package dev.skyrend.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public class SkyrendClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx ->
            FirmamentRenderer.render(ctx.matrixStack(), ctx.camera().getPos())
        );

        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
            FirmamentOverlay.render(drawContext)
        );
    }
}
