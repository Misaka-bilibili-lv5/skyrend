package dev.skyrend.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class FirmamentOverlay {

    private FirmamentOverlay() {}

    public static void render(DrawContext ctx) {
        float flash = FirmamentRenderer.getFlash();
        if (flash <= 0.001f) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();

        int a = (int) (flash * 210);
        if (a > 0) {
            ctx.fill(0, 0, w, h, (a << 24) | 0xE8D0FF);
        }

        int b = (int) (flash * 120);
        if (b > 0) {
            ctx.fill(0, 0, w, 2, (b << 24) | 0xA060FF);
            ctx.fill(0, h - 2, w, h, (b << 24) | 0xA060FF);
            ctx.fill(0, 0, 2, h, (b << 24) | 0xA060FF);
            ctx.fill(w - 2, 0, w, h, (b << 24) | 0xA060FF);
        }
    }
}
