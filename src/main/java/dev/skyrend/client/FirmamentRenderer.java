package dev.skyrend.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class FirmamentRenderer {

    private static final long LIFE_MS = 14000L;
    private static final double TAU = Math.PI * 2.0;

    private static final class Beam {
        final Vec3d center;
        final long t0;
        final double maxRadius;
        Beam(Vec3d c, long t, double r) { center = c; t0 = t; maxRadius = r; }
    }

    private static final List<Beam> BEAMS = new ArrayList<>();

    private FirmamentRenderer() {}

    public static void start(Vec3d center, double maxRadius) {
        BEAMS.add(new Beam(center, System.currentTimeMillis(), maxRadius));
    }

    public static float getSkyDarken() {
        long now = System.currentTimeMillis();
        float max = 0f;
        for (Beam b : BEAMS) {
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            float v = (float) (life * Math.min(1.0, age * 4.0));
            if (v > max) max = v;
        }
        return max;
    }

    public static float getShake() {
        long now = System.currentTimeMillis();
        float max = 0f;
        for (Beam b : BEAMS) {
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            float v = (float) (life * Math.max(0.0, 1.0 - age * 0.55));
            if (v > max) max = v;
        }
        return max;
    }

    public static void render(MatrixStack matrices, Vec3d camPos) {
        long now = System.currentTimeMillis();
        BEAMS.removeIf(b -> now - b.t0 > LIFE_MS);
        if (BEAMS.isEmpty()) return;

        Matrix4f mat = matrices.peek().getPositionMatrix();

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        for (Beam b : BEAMS) {
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            double radius = Math.min(b.maxRadius, age * 26.0);

            double px = b.center.x - camPos.x;
            double py = b.center.y - camPos.y;
            double pz = b.center.z - camPos.z;

            double bottom = -64 - py;
            double top = 340 - py;

            float pulse = (float) (0.72 + 0.28 * Math.sin(age * 17.0));
            float fade = (float) life;

            double skyY = 300 - py;
            for (int i = 0; i < 4; i++) {
                double rr = 34 + i * 20;
                float aa = fade * (0.34f - i * 0.07f);
                if (aa > 0.005f) ring(buf, mat, px, skyY, pz, rr, rr * 0.11, aa);
            }

            for (int i = 0; i < 3; i++) {
                double rr = radius * (1.0 - i * 0.20);
                if (rr < 0.5) continue;
                float aa = fade * (0.55f - i * 0.14f);
                ring(buf, mat, px, py + 0.25 + i * 0.08, pz, rr, rr * 0.09 + 0.7, aa);
            }

            cylinder(buf, mat, px, py, pz, 11.0, bottom, top, 0.50f, 0.16f, 1.00f, 0.26f * fade, 0.0f, 24);
            cylinder(buf, mat, px, py, pz, 3.6, bottom, top, 0.86f, 0.52f, 1.00f, 0.58f * fade * pulse, 0.0f, 18);
            cylinder(buf, mat, px, py, pz, 1.4, bottom, top, 1.00f, 0.96f, 1.00f, 0.92f * fade * pulse, 0.0f, 12);

            for (int i = 0; i < 9; i++) {
                double a = hash2(i, 1) * TAU;
                double d = 9.0 + hash2(i, 2) * (b.maxRadius * 0.88);
                double ox = Math.cos(a) * d;
                double oz = Math.sin(a) * d;
                double hTop = top * (0.30 + hash2(i, 3) * 0.68);
                double w = 0.9 + hash2(i, 5) * 2.2;
                float aw = fade * 0.42f * (0.45f + (float) hash2(i, 4) * 0.55f);
                cylinder(buf, mat, px + ox, py, pz + oz, w, bottom, hTop, 0.80f, 0.42f, 1.00f, aw, 0.0f, 10);
            }

            for (int i = 0; i < 28; i++) {
                double a = hash2(i, 11) * TAU;
                double d = hash2(i, 12) * radius * 0.95;
                double ox = Math.cos(a) * d;
                double oz = Math.sin(a) * d;
                double hTop = py + 6.0 + hash2(i, 13) * 26.0;
                double w = 0.35 + hash2(i, 14) * 0.8;
                float aw = fade * 0.55f * pulse;
                cylinder(buf, mat, px + ox, py - 2.0, pz + oz, w, py - 2.0, hTop, 0.95f, 0.70f, 1.00f, aw, 0.0f, 6);
            }
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void cylinder(BufferBuilder buf, Matrix4f mat,
                                 double cx, double baseY, double cz,
                                 double r, double y0, double y1,
                                 float cr, float cg, float cb,
                                 float aBottom, float aTop, int seg) {
        for (int i = 0; i < seg; i++) {
            double a0 = (i * TAU) / seg;
            double a1 = ((i + 1) * TAU) / seg;
            double x0 = cx + Math.cos(a0) * r;
            double z0 = cz + Math.sin(a0) * r;
            double x1 = cx + Math.cos(a1) * r;
            double z1 = cz + Math.sin(a1) * r;

            buf.vertex(mat, (float) x0, (float) y0, (float) z0).color(cr, cg, cb, aBottom);
            buf.vertex(mat, (float) x1, (float) y0, (float) z1).color(cr, cg, cb, aBottom);
            buf.vertex(mat, (float) x1, (float) y1, (float) z1).color(cr, cg, cb, aTop);
            buf.vertex(mat, (float) x0, (float) y1, (float) z0).color(cr, cg, cb, aTop);
        }
    }

    private static void ring(BufferBuilder buf, Matrix4f mat,
                             double cx, double cy, double cz,
                             double radius, double width, float alpha) {
        int seg = 96;
        for (int i = 0; i < seg; i++) {
            double a0 = (i * TAU) / seg;
            double a1 = ((i + 1) * TAU) / seg;

            double x0 = cx + Math.cos(a0) * radius;
            double z0 = cz + Math.sin(a0) * radius;
            double x1 = cx + Math.cos(a1) * radius;
            double z1 = cz + Math.sin(a1) * radius;

            double i0 = cx + Math.cos(a0) * (radius - width);
            double j0 = cz + Math.sin(a0) * (radius - width);
            double i1 = cx + Math.cos(a1) * (radius - width);
            double j1 = cz + Math.sin(a1) * (radius - width);

            buf.vertex(mat, (float) i0, (float) cy, (float) j0).color(0.45f, 0.25f, 1.0f, 0.0f);
            buf.vertex(mat, (float) x0, (float) cy, (float) z0).color(0.92f, 0.80f, 1.0f, alpha);
            buf.vertex(mat, (float) x1, (float) cy, (float) z1).color(0.92f, 0.80f, 1.0f, alpha);
            buf.vertex(mat, (float) i1, (float) cy, (float) j1).color(0.45f, 0.25f, 1.0f, 0.0f);
        }
    }

    private static double hash2(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        return (h & 0xFFFF) / 65535.0;
    }
}
