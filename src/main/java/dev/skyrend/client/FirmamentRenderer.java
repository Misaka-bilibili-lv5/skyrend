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

    private static final long LIFE_MS = 20000L;
    private static final double TAU = Math.PI * 2.0;

    private static final class Beam {
        final Vec3d center;
        final long t0;
        final double maxRadius;
        final boolean transcendent;
        final boolean domain;
        Beam(Vec3d c, long t, double r, boolean tr, boolean dm) {
            center = c; t0 = t; maxRadius = r; transcendent = tr; domain = dm;
        }
    }

    private static final List<Beam> BEAMS = new ArrayList<>();

    private FirmamentRenderer() {}

    public static void start(Vec3d center, double maxRadius, boolean transcendent) {
        BEAMS.add(new Beam(center, System.currentTimeMillis(), maxRadius, transcendent, false));
    }

    public static void startDomain(Vec3d center) {
        BEAMS.add(new Beam(center, System.currentTimeMillis(), 26.0, false, true));
    }

    public static float getSkyDarken() {
        long now = System.currentTimeMillis();
        float max = 0f;
        for (Beam b : BEAMS) {
            if (b.domain) continue;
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
            if (b.domain) continue;
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            float v = (float) (life * Math.max(0.0, 1.0 - age * 0.50));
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

            double bottom = -70 - py;
            double top = 360 - py;
            float pulse = (float) (0.76 + 0.24 * Math.sin(age * 17.0));
            float fade = (float) life;

            if (b.domain) {
                for (int i = 0; i < 3; i++) {
                    double rr = b.maxRadius * (1.0 - i * 0.12);
                    float aa = fade * (0.45f - i * 0.10f);
                    ring(buf, mat, px, py + 0.3 + i * 0.15, pz, rr, rr * 0.06 + 0.6, aa);
                }
                for (int i = 0; i < 24; i++) {
                    double a = hash2(i, 41) * TAU + age * 0.5;
                    double dd = b.maxRadius * (0.4 + hash2(i, 42) * 0.6);
                    double ox = Math.cos(a) * dd;
                    double oz = Math.sin(a) * dd;
                    cylinderFlow(buf, mat, px + ox, pz + oz, 0.6, py - 1, py + 14,
                        0.85f, 0.65f, 1.0f, fade * 0.4f, age + i, 6, 6);
                }
                continue;
            }

            for (int i = 0; i < 4; i++) {
                double rr = 34 + i * 20;
                float aa = fade * (0.34f - i * 0.07f);
                if (aa > 0.005f) ring(buf, mat, px, 300 - py, pz, rr, rr * 0.11, aa);
            }

            for (int i = 0; i < 4; i++) {
                double rr = radius * (1.0 - i * 0.16);
                if (rr < 0.5) continue;
                float aa = fade * (0.62f - i * 0.13f);
                ring(buf, mat, px, py + 0.25 + i * 0.10, pz, rr, rr * 0.10 + 0.8, aa);
            }

            for (int i = 0; i < 8; i++) {
                double f = i / 7.0;
                double yy = py - 3.5 + f * 11.0;
                double rr = 6.5 * Math.sin(f * Math.PI);
                if (rr < 0.4) continue;
                ring(buf, mat, px, yy, pz, rr, rr * 0.50, 0.55f * fade * pulse);
            }

            cylinder(buf, mat, px, pz, 15.0, bottom, top, 0.44f, 0.12f, 1.00f, 0.20f * fade, 24);
            cylinderFlow(buf, mat, px, pz, 4.2, bottom, top, 0.80f, 0.44f, 1.00f, 0.72f * fade, age, 18, 16);
            cylinderFlow(buf, mat, px, pz, 2.2, bottom, top, 1.00f, 0.97f, 1.00f, 1.05f * fade, age, 14, 20);
            cylinder(buf, mat, px, pz, 0.9, bottom, top, 1.00f, 1.00f, 1.00f, (float) (1.15 * fade * pulse), 10);

            int subCount = b.transcendent ? 12 : 6;
            for (int i = 0; i < subCount; i++) {
                double a = hash2(i, 1) * TAU;
                double d = 11.0 + hash2(i, 2) * (b.maxRadius * 0.85);
                double ox = Math.cos(a) * d;
                double oz = Math.sin(a) * d;
                double hTop = py + 60.0 + hash2(i, 3) * (top - py) * 0.85;
                double w = 1.8 + hash2(i, 5) * 3.4;
                float aw = fade * 0.62f * (0.55f + (float) hash2(i, 4) * 0.45f);
                cylinderFlow(buf, mat, px + ox, pz + oz, w, bottom, hTop,
                    0.82f, 0.40f, 1.00f, aw, age + i, 10, 12);
            }

            for (int i = 0; i < 18; i++) {
                double a = hash2(i, 11) * TAU;
                double d = hash2(i, 12) * radius * 0.95;
                double ox = Math.cos(a) * d;
                double oz = Math.sin(a) * d;
                double hTop = py + 8.0 + hash2(i, 13) * 30.0;
                double w = 0.5 + hash2(i, 14) * 1.1;
                float aw = fade * 0.72f * pulse;
                cylinderFlow(buf, mat, px + ox, pz + oz, w, py - 2.5, hTop,
                    1.00f, 0.85f, 1.00f, aw, age + i * 0.7, 6, 8);
            }

            int maxAftershocks = b.transcendent ? 40 : 20;
            for (int i = 0; i < maxAftershocks; i++) {
                double t0 = i * 0.75;
                if (age < t0) break;
                double localAge = age - t0;
                if (localAge > 2.2) continue;
                float la = (float) (1.0 - localAge / 2.2);
                double a = hash2(i, 21) * TAU;
                double d = hash2(i, 22) * b.maxRadius;
                double ox = Math.cos(a) * d;
                double oz = Math.sin(a) * d;
                cylinderFlow(buf, mat, px + ox, pz + oz, 1.3, py - 2.0, py + 90.0,
                    0.92f, 0.62f, 1.00f, la * 0.75f, age, 8, 8);
            }
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void cylinder(BufferBuilder buf, Matrix4f mat,
                                 double cx, double cz, double r,
                                 double y0, double y1,
                                 float cr, float cg, float cb,
                                 float alpha, int seg) {
        for (int i = 0; i < seg; i++) {
            double a0 = (i * TAU) / seg;
            double a1 = ((i + 1) * TAU) / seg;
            double x0 = cx + Math.cos(a0) * r;
            double z0 = cz + Math.sin(a0) * r;
            double x1 = cx + Math.cos(a1) * r;
            double z1 = cz + Math.sin(a1) * r;

            buf.vertex(mat, (float) x0, (float) y0, (float) z0).color(cr, cg, cb, alpha);
            buf.vertex(mat, (float) x1, (float) y0, (float) z1).color(cr, cg, cb, alpha);
            buf.vertex(mat, (float) x1, (float) y1, (float) z1).color(cr, cg, cb, alpha);
            buf.vertex(mat, (float) x0, (float) y1, (float) z0).color(cr, cg, cb, alpha);
        }
    }

    private static void cylinderFlow(BufferBuilder buf, Matrix4f mat,
                                     double cx, double cz, double r,
                                     double y0, double y1,
                                     float cr, float cg, float cb,
                                     float baseAlpha, double time,
                                     int seg, int bands) {
        double step = (y1 - y0) / bands;
        for (int b = 0; b < bands; b++) {
            double ya = y0 + b * step;
            double yb = ya + step;
            double mid = (ya + yb) * 0.5;

            float f0 = (float) (0.40 + 0.60 * Math.sin(mid * 0.26 - time * 15.0));
            float f1 = (float) (0.40 + 0.60 * Math.sin((mid + step * 0.5) * 0.26 - time * 15.0));
            float a0 = baseAlpha * f0;
            float a1 = baseAlpha * f1;

            for (int i = 0; i < seg; i++) {
                double ang0 = (i * TAU) / seg;
                double ang1 = ((i + 1) * TAU) / seg;

                double warp0 = 1.0 + 0.16 * Math.sin(ang0 * 5.0 + time * 3.2);
                double warp1 = 1.0 + 0.16 * Math.sin(ang1 * 5.0 + time * 3.2);

                double x0 = cx + Math.cos(ang0) * r * warp0;
                double z0 = cz + Math.sin(ang0) * r * warp0;
                double x1 = cx + Math.cos(ang1) * r * warp1;
                double z1 = cz + Math.sin(ang1) * r * warp1;

                buf.vertex(mat, (float) x0, (float) ya, (float) z0).color(cr, cg, cb, a0);
                buf.vertex(mat, (float) x1, (float) ya, (float) z1).color(cr, cg, cb, a0);
                buf.vertex(mat, (float) x1, (float) yb, (float) z1).color(cr, cg, cb, a1);
                buf.vertex(mat, (float) x0, (float) yb, (float) z0).color(cr, cg, cb, a1);
            }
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
