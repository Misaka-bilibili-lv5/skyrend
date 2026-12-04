package dev.skyrend.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class FirmamentRenderer {

    private static final long LIFE_MS = 20000L;
    private static final double TAU = Math.PI * 2.0;

    private static final Identifier BEAM_TEX = Identifier.of("skyrend", "textures/effect/beam.png");
    private static final Identifier GLOW_TEX = Identifier.of("skyrend", "textures/effect/glow.png");
    private static final Identifier SPARK_TEX = Identifier.of("skyrend", "textures/effect/spark.png");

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

    public static float getFlash() {
        long now = System.currentTimeMillis();
        float max = 0f;
        for (Beam b : BEAMS) {
            if (b.domain) continue;
            double age = (now - b.t0) / 1000.0;
            if (age > 0.9) continue;
            float v = (float) Math.max(0.0, 1.0 - age / 0.9);
            if (v > max) max = v;
        }
        return max;
    }

    public static void render(MatrixStack matrices, Vec3d camPos) {
        long now = System.currentTimeMillis();
        BEAMS.removeIf(b -> now - b.t0 > LIFE_MS);
        if (BEAMS.isEmpty()) return;

        Matrix4f mat = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);

        solidPass(mat, camPos, now);

        RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        structurePass(mat, camPos, now);
        wallPass(mat, camPos, now);
        texturePass(mat, camPos, now);
        RenderSystem.defaultBlendFunc();

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void solidPass(Matrix4f mat, Vec3d camPos, long now) {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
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
                    ring(buf, mat, px, py + 0.3 + i * 0.15, pz, rr, rr * 0.06 + 0.6, fade * (0.45f - i * 0.10f));
                }
                continue;
            }

            for (int i = 0; i < 4; i++) {
                double rr = radius * (1.0 - i * 0.16);
                if (rr < 0.5) continue;
                ring(buf, mat, px, py + 0.25 + i * 0.10, pz, rr, rr * 0.10 + 0.8, fade * (0.62f - i * 0.13f));
            }

            cylinder(buf, mat, px, pz, 2.6, bottom, top, 0.90f, 0.60f, 1.00f, 0.30f * fade, 14);
            cylinder(buf, mat, px, pz, 0.7, bottom, top, 1.00f, 1.00f, 1.00f, (float) (0.75 * fade * pulse), 8);
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void wallPass(Matrix4f mat, Vec3d camPos, long now) {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        boolean any = false;

        for (Beam b : BEAMS) {
            if (b.domain) continue;
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            double radius = Math.min(b.maxRadius, age * 26.0);

            double px = b.center.x - camPos.x;
            double py = b.center.y - camPos.y;
            double pz = b.center.z - camPos.z;
            float fade = (float) life;

            if (radius > 1.5 && radius < b.maxRadius) {
                int seg = 72;
                double wallH = 10.0 + radius * 0.10;
                double innerR = radius * 0.93;

                for (int i = 0; i < seg; i++) {
                    double a0 = (i * TAU) / seg;
                    double a1 = ((i + 1) * TAU) / seg;

                    float w0 = 0.5f + 0.5f * (float) Math.sin(a0 * 7.0 + age * 9.0);
                    float w1 = 0.5f + 0.5f * (float) Math.sin(a1 * 7.0 + age * 9.0);

                    buf.vertex(mat, (float) (px + Math.cos(a0) * radius), (float) py, (float) (pz + Math.sin(a0) * radius)).color(0.95f, 0.80f, 1.0f, 0.85f * fade * w0);
                    buf.vertex(mat, (float) (px + Math.cos(a1) * radius), (float) py, (float) (pz + Math.sin(a1) * radius)).color(0.95f, 0.80f, 1.0f, 0.85f * fade * w1);
                    buf.vertex(mat, (float) (px + Math.cos(a1) * innerR), (float) (py + wallH), (float) (pz + Math.sin(a1) * innerR)).color(0.60f, 0.30f, 1.0f, 0.0f);
                    buf.vertex(mat, (float) (px + Math.cos(a0) * innerR), (float) (py + wallH), (float) (pz + Math.sin(a0) * innerR)).color(0.60f, 0.30f, 1.0f, 0.0f);
                    any = true;
                }
            }

            int pulses = 7;
            for (int k = 0; k < pulses; k++) {
                double pt = age - k * 0.55;
                if (pt < 0 || pt > 1.6) continue;
                double pr = pt * 46.0;
                if (pr > b.maxRadius * 1.3) continue;
                float pa = (float) (1.0 - pt / 1.6) * fade * 0.42f;

                int layers = 5;
                for (int L = 0; L < layers; L++) {
                    double h = pr * (L / (double) layers) * 0.95;
                    double rr = Math.sqrt(Math.max(0.0, pr * pr - h * h));
                    if (rr < 0.4) continue;
                    ring(buf, mat, px, py + h, pz, rr, Math.max(0.6, rr * 0.05), pa);
                    any = true;
                }
            }
        }

        if (any) {
            BufferRenderer.drawWithGlobalProgram(buf.end());
        }
    }
    private static void structurePass(Matrix4f mat, Vec3d camPos, long now) {
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);

        for (Beam b : BEAMS) {
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            double radius = Math.min(b.maxRadius, age * 26.0);

            double px = b.center.x - camPos.x;
            double py = b.center.y - camPos.y;
            double pz = b.center.z - camPos.z;
            float fade = (float) life;
            float pulse = (float) (0.78 + 0.22 * Math.sin(age * 15.0));

            if (b.domain) {
                for (int i = 0; i < 24; i++) {
                    double a = (i / 24.0) * TAU + age * 0.35;
                    double d = b.maxRadius;
                    Matrix4f mm = new Matrix4f(mat);
                    mm.translate((float) (px + Math.cos(a) * d), (float) (py + 0.6), (float) (pz + Math.sin(a) * d));
                    mm.rotateY((float) (-a));
                    mm.scale(0.9f, 0.16f, 2.6f);
                    box(buf, mm, 0.85f, 0.55f, 1.0f, fade * 0.75f);
                }
                continue;
            }

            double coreY = py + 16.0 + Math.sin(age * 1.1) * 1.6;

            Matrix4f mc = new Matrix4f(mat);
            mc.translate((float) px, (float) coreY, (float) pz);
            mc.rotateY((float) (age * 1.4));
            mc.rotateX((float) (age * 0.9));
            mc.scale(3.4f);
            box(buf, mc, 1.0f, 0.95f, 1.0f, fade * 0.95f * pulse);

            Matrix4f mi = new Matrix4f(mat);
            mi.translate((float) px, (float) coreY, (float) pz);
            mi.rotateY((float) (-age * 2.1));
            mi.rotateZ((float) (age * 1.6));
            mi.scale(1.6f);
            box(buf, mi, 0.85f, 0.52f, 1.0f, fade * 0.90f);

            for (int ring = 0; ring < 2; ring++) {
                double ry = ring == 0 ? 6.5 : 9.0;
                double swing = ring == 0 ? age * 0.80 : -age * 1.10;
                float ra = ring == 0 ? 0.90f : 0.62f;
                for (int i = 0; i < 4; i++) {
                    double ang = i * Math.PI * 0.5 + swing;
                    Matrix4f mr = new Matrix4f(mat);
                    mr.translate((float) (px + Math.cos(ang) * ry), (float) coreY, (float) (pz + Math.sin(ang) * ry));
                    mr.rotateY((float) (-ang));
                    mr.scale(0.55f, 0.55f, (float) (ry * 1.35));
                    box(buf, mr, 0.95f, 0.75f, 1.0f, fade * ra);
                }
            }

            for (int i = 0; i < 3; i++) {
                double rr = 11.0 + i * 3.6;
                double yy = coreY + Math.sin(age * 1.3 + i * 1.2) * 2.6;
                double dir = (i % 2 == 0) ? 1.0 : -1.0;
                for (int k = 0; k < 8; k++) {
                    double ang = (k / 8.0) * TAU + age * (0.55 + i * 0.35) * dir;
                    Matrix4f mr = new Matrix4f(mat);
                    mr.translate((float) (px + Math.cos(ang) * rr), (float) yy, (float) (pz + Math.sin(ang) * rr));
                    mr.rotateY((float) (-ang));
                    mr.scale(0.5f, 0.5f, 2.5f);
                    box(buf, mr, 0.90f, 0.62f, 1.0f, fade * 0.70f);
                }
            }

            int shards = b.transcendent ? 52 : 30;
            for (int i = 0; i < shards; i++) {
                double a = hash2(i, 61) * TAU;
                double d = 16.0 + hash2(i, 62) * radius * 1.10;
                double baseY = py - 4.0 + hash2(i, 63) * 34.0;
                double spin = age * (0.9 + hash2(i, 64) * 2.8);
                double s = 0.35 + hash2(i, 65) * 1.9;
                double rx = hash2(i, 66) * 6.2832;
                double rz = hash2(i, 67) * 6.2832;
                double bob = Math.sin(age * 1.3 + hash2(i, 68) * 6.2832) * 3.2;

                Matrix4f mm = new Matrix4f(mat);
                mm.translate((float) (px + Math.cos(a) * d), (float) (baseY + bob), (float) (pz + Math.sin(a) * d));
                mm.rotateY((float) spin);
                mm.rotateX((float) (rx + spin * 0.6));
                mm.rotateZ((float) (rz + spin * 0.35));
                mm.scale((float) s);
                box(buf, mm, 1.0f, 0.88f, 1.0f, fade * 0.85f * pulse);
            }

            for (int s = 0; s < 6; s++) {
                double baseAng = (s / 6.0) * TAU;
                int segs = 56;
                for (int i = 0; i < segs; i++) {
                    double t0 = i / (double) segs;
                    double t1 = (i + 1) / (double) segs;
                    double y0 = py - 5 + t0 * 130.0;
                    double y1 = py - 5 + t1 * 130.0;
                    double ang0 = baseAng + t0 * 5.5 + age * 1.6;
                    double ang1 = baseAng + t1 * 5.5 + age * 1.6;
                    double r0 = 5.0 + t0 * 11.0;
                    double r1 = 5.0 + t1 * 11.0;
                    float aa = fade * 0.55f * (1.0f - (float) t0);
                    if (aa <= 0.01f) continue;
                    ribbon(buf, mat,
                        px + Math.cos(ang0) * r0, y0, pz + Math.sin(ang0) * r0,
                        px + Math.cos(ang1) * r1, y1, pz + Math.sin(ang1) * r1,
                        0.28, 0.85f, 0.60f, 1.0f, aa);
                }
            }

            for (int i = 0; i < 18; i++) {
                double a = (i / 18.0) * TAU + age * 0.5;
                double d = 26.0;
                Matrix4f mm = new Matrix4f(mat);
                mm.translate((float) (px + Math.cos(a) * d), (float) (py + 0.7), (float) (pz + Math.sin(a) * d));
                mm.rotateY((float) (-a));
                mm.scale(1.2f, 0.18f, 3.4f);
                box(buf, mm, 0.90f, 0.70f, 1.0f, fade * 0.8f);
            }
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());
    }

    private static void texturePass(Matrix4f mat, Vec3d camPos, long now) {
        Tessellator tess = Tessellator.getInstance();
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);

        boolean anyBeam = false;
        RenderSystem.setShaderTexture(0, BEAM_TEX);
        BufferBuilder bb = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

        for (Beam b : BEAMS) {
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            double radius = Math.min(b.maxRadius, age * 26.0);

            double px = b.center.x - camPos.x;
            double py = b.center.y - camPos.y;
            double pz = b.center.z - camPos.z;
            double bottom = -70 - py;
            double top = 360 - py;
            float fade = (float) life;
            float pulse = (float) (0.80 + 0.20 * Math.sin(age * 17.0));

            if (b.domain) {
                beamQuad(bb, mat, px, pz, py - 1, py + 16, 3.0, 0.8f, 0.5f, 1.0f, fade * 0.5f);
                anyBeam = true;
                continue;
            }

            beamQuad(bb, mat, px, pz, bottom, top, 13.0, 0.85f, 0.55f, 1.0f, fade * 0.55f);
            beamQuad(bb, mat, px, pz, bottom, top, 3.4, 1.00f, 0.92f, 1.0f, fade * 1.05f * pulse);
            anyBeam = true;

            int subCount = b.transcendent ? 12 : 6;
            for (int i = 0; i < subCount; i++) {
                double a = hash2(i, 1) * TAU;
                double d = 11.0 + hash2(i, 2) * (b.maxRadius * 0.85);
                double hTop = py + 60.0 + hash2(i, 3) * (top - py) * 0.85;
                double w = 1.8 + hash2(i, 5) * 3.4;
                float aw = fade * 0.55f * (0.5f + (float) hash2(i, 4) * 0.5f);
                beamQuad(bb, mat, px + Math.cos(a) * d, pz + Math.sin(a) * d,
                    bottom, hTop, w, 0.80f, 0.40f, 1.0f, aw);
            }

            for (int i = 0; i < 40; i++) {
                double a = hash2(i, 11) * TAU;
                double d = hash2(i, 12) * radius * 1.05;
                double hTop = py + 6.0 + hash2(i, 13) * 46.0;
                double w = 0.4 + hash2(i, 14) * 1.0;
                beamQuad(bb, mat, px + Math.cos(a) * d, pz + Math.sin(a) * d,
                    py - 2.5, hTop, w, 1.00f, 0.85f, 1.0f, fade * 0.62f * pulse);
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
                beamQuad(bb, mat, px + Math.cos(a) * d, pz + Math.sin(a) * d,
                    py - 2.0, py + 90.0, 1.6, 0.92f, 0.62f, 1.0f, la * 0.80f);
            }
        }

        if (anyBeam) {
            BufferRenderer.drawWithGlobalProgram(bb.end());
        }

        boolean anyGlow = false;
        RenderSystem.setShaderTexture(0, GLOW_TEX);
        BufferBuilder gb = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

        for (Beam b : BEAMS) {
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);

            double px = b.center.x - camPos.x;
            double py = b.center.y - camPos.y;
            double pz = b.center.z - camPos.z;
            float fade = (float) life;
            float pulse = (float) (0.80 + 0.20 * Math.sin(age * 17.0));

            if (b.domain) {
                glowFlat(gb, mat, px, py + 0.3, pz, b.maxRadius, 0.7f, 0.4f, 1.0f, fade * 0.6f);
                anyGlow = true;
                continue;
            }

            glowFlat(gb, mat, px, py + 0.3, pz, 34.0, 0.85f, 0.55f, 1.0f, fade * 0.85f);
            glowFlat(gb, mat, px, py + 2.0, pz, 12.0, 1.00f, 0.95f, 1.0f, fade * pulse);
            glowFlat(gb, mat, px, 300 - py, pz, 90.0, 0.60f, 0.28f, 1.0f, fade * 0.45f);
            anyGlow = true;

            for (int i = 0; i < 7; i++) {
                double f = i / 6.0;
                double yy = py - 3.0 + f * 10.0;
                double rr = 8.0 * Math.sin(f * Math.PI);
                if (rr < 0.5) continue;
                glowFlat(gb, mat, px, yy, pz, rr, 1.00f, 0.90f, 1.0f, fade * 0.55f * pulse);
            }
        }

        if (anyGlow) {
            BufferRenderer.drawWithGlobalProgram(gb.end());
        }

        boolean anySpark = false;
        RenderSystem.setShaderTexture(0, SPARK_TEX);
        BufferBuilder sb = tess.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);

        for (Beam b : BEAMS) {
            if (b.domain) continue;
            double age = (now - b.t0) / 1000.0;
            double life = 1.0 - Math.min(1.0, (now - b.t0) / (double) LIFE_MS);
            double radius = Math.min(b.maxRadius, age * 26.0);

            double px = b.center.x - camPos.x;
            double py = b.center.y - camPos.y;
            double pz = b.center.z - camPos.z;
            float fade = (float) life;

            int count = b.transcendent ? 1200 : 720;
            for (int i = 0; i < count; i++) {
                double a = hash2(i, 51) * TAU;
                double d = hash2(i, 52) * radius * 1.30;
                double ox = Math.cos(a) * d;
                double oz = Math.sin(a) * d;
                double baseY = py - 4.0 + hash2(i, 53) * 16.0;
                double speed = 2.0 + hash2(i, 54) * 7.0;
                double rise = ((age * speed + hash2(i, 55) * 80.0) % 95.0);
                double yy = baseY + rise;
                double sz = 0.30 + hash2(i, 56) * 0.55;
                float al = fade * 0.9f * (1.0f - (float) (rise / 95.0));
                if (al <= 0.02f) continue;
                sparkQuad(sb, mat, px + ox, yy, pz + oz, sz, al);
                anySpark = true;
            }
        }

        if (anySpark) {
            BufferRenderer.drawWithGlobalProgram(sb.end());
        }
    }

    private static void sparkQuad(BufferBuilder buf, Matrix4f mat,
                                  double x, double y, double z, double s, float a) {
        buf.vertex(mat, (float) (x - s), (float) (y + s), (float) z).texture(0f, 0f).color(1f, 1f, 1f, a);
        buf.vertex(mat, (float) (x + s), (float) (y + s), (float) z).texture(1f, 0f).color(1f, 1f, 1f, a);
        buf.vertex(mat, (float) (x + s), (float) (y - s), (float) z).texture(1f, 1f).color(1f, 1f, 1f, a);
        buf.vertex(mat, (float) (x - s), (float) (y - s), (float) z).texture(0f, 1f).color(1f, 1f, 1f, a);

        buf.vertex(mat, (float) x, (float) (y + s), (float) (z - s)).texture(0f, 0f).color(1f, 1f, 1f, a);
        buf.vertex(mat, (float) x, (float) (y + s), (float) (z + s)).texture(1f, 0f).color(1f, 1f, 1f, a);
        buf.vertex(mat, (float) x, (float) (y - s), (float) (z + s)).texture(1f, 1f).color(1f, 1f, 1f, a);
        buf.vertex(mat, (float) x, (float) (y - s), (float) (z - s)).texture(0f, 1f).color(1f, 1f, 1f, a);
    }

    private static void box(BufferBuilder buf, Matrix4f m,
                            float r, float g, float b, float a) {
        face(buf, m, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, r, g, b, a);
        face(buf, m, 0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, r, g, b, a);
        face(buf, m, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f, r, g, b, a);
        face(buf, m, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, r, g, b, a);
        face(buf, m, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, r, g, b, a);
        face(buf, m, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, r, g, b, a);
    }

    private static void face(BufferBuilder buf, Matrix4f m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float r, float g, float b, float a) {
        buf.vertex(m, x1, y1, z1).color(r, g, b, a);
        buf.vertex(m, x2, y2, z2).color(r, g, b, a);
        buf.vertex(m, x3, y3, z3).color(r, g, b, a);
        buf.vertex(m, x4, y4, z4).color(r, g, b, a);
    }

    private static void ribbon(BufferBuilder buf, Matrix4f mat,
                               double x0, double y0, double z0,
                               double x1, double y1, double z1,
                               double w, float cr, float cg, float cb, float a) {
        double dx = x1 - x0, dz = z1 - z0;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-5) return;
        double nx = -dz / len * w;
        double nz = dx / len * w;

        buf.vertex(mat, (float) (x0 - nx), (float) y0, (float) (z0 - nz)).color(cr, cg, cb, 0f);
        buf.vertex(mat, (float) (x0 + nx), (float) y0, (float) (z0 + nz)).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x1 + nx), (float) y1, (float) (z1 + nz)).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x1 - nx), (float) y1, (float) (z1 - nz)).color(cr, cg, cb, 0f);
    }

    private static void beamQuad(BufferBuilder buf, Matrix4f mat,
                                 double x, double z, double y0, double y1,
                                 double hw, float cr, float cg, float cb, float a) {
        buf.vertex(mat, (float) (x - hw), (float) y1, (float) z).texture(0f, 0f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x + hw), (float) y1, (float) z).texture(1f, 0f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x + hw), (float) y0, (float) z).texture(1f, 1f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x - hw), (float) y0, (float) z).texture(0f, 1f).color(cr, cg, cb, a);

        buf.vertex(mat, (float) x, (float) y1, (float) (z - hw)).texture(0f, 0f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) x, (float) y1, (float) (z + hw)).texture(1f, 0f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) x, (float) y0, (float) (z + hw)).texture(1f, 1f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) x, (float) y0, (float) (z - hw)).texture(0f, 1f).color(cr, cg, cb, a);
    }

    private static void glowFlat(BufferBuilder buf, Matrix4f mat,
                                 double x, double y, double z, double rad,
                                 float cr, float cg, float cb, float a) {
        buf.vertex(mat, (float) (x - rad), (float) y, (float) (z - rad)).texture(0f, 0f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x - rad), (float) y, (float) (z + rad)).texture(0f, 1f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x + rad), (float) y, (float) (z + rad)).texture(1f, 1f).color(cr, cg, cb, a);
        buf.vertex(mat, (float) (x + rad), (float) y, (float) (z - rad)).texture(1f, 0f).color(cr, cg, cb, a);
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

    private static void ring(BufferBuilder buf, Matrix4f mat,
                             double cx, double cy, double cz,
                             double radius, double width, float alpha) {
        int seg = 72;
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
