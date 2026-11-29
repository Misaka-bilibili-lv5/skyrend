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

    public static void render(MatrixStack matrices, Vec3d camPos, float tickDelta) {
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
            double top = 320 - py;

            float w = 5.0f;
            float aBottom = (float) (0.85 * life);
            float aTop = 0.0f;

            float r = 0.72f, g = 0.42f, bl = 1.0f;

            quad(buf, mat,
                px - w, bottom, pz, px + w, bottom, pz,
                px + w, top, pz, px - w, top, pz,
                r, g, bl, aBottom, aTop);

            quad(buf, mat,
                px, bottom, pz - w, px, bottom, pz + w,
                px, top, pz + w, px, top, pz - w,
                r, g, bl, aBottom, aTop);

            float coreW = 1.6f;
            float aCore = (float) (0.95 * life);
            quad(buf, mat,
                px - coreW, bottom, pz, px + coreW, bottom, pz,
                px + coreW, top, pz, px - coreW, top, pz,
                1.0f, 0.96f, 1.0f, aCore, 0.0f);

            quad(buf, mat,
                px, bottom, pz - coreW, px, bottom, pz + coreW,
                px, top, pz + coreW, px, top, pz - coreW,
                1.0f, 0.96f, 1.0f, aCore, 0.0f);

            if (radius > 1.0 && radius < b.maxRadius) {
                ring(buf, mat, px, py + 0.3, pz, radius, radius * 0.06 + 0.8,
                    (float) (0.9 * life));
            }
        }

        BufferRenderer.drawWithGlobalProgram(buf.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder buf, Matrix4f mat,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             double x3, double y3, double z3,
                             double x4, double y4, double z4,
                             float r, float g, float b,
                             float aBottom, float aTop) {
        buf.vertex(mat, (float) x1, (float) y1, (float) z1).color(r, g, b, aBottom);
        buf.vertex(mat, (float) x2, (float) y2, (float) z2).color(r, g, b, aBottom);
        buf.vertex(mat, (float) x3, (float) y3, (float) z3).color(r, g, b, aTop);
        buf.vertex(mat, (float) x4, (float) y4, (float) z4).color(r, g, b, aTop);
    }

    private static void ring(BufferBuilder buf, Matrix4f mat,
                             double cx, double cy, double cz,
                             double radius, double width, float alpha) {
        int seg = 96;
        for (int i = 0; i < seg; i++) {
            double a0 = (i * Math.PI * 2.0) / seg;
            double a1 = ((i + 1) * Math.PI * 2.0) / seg;

            double x0 = cx + Math.cos(a0) * radius;
            double z0 = cz + Math.sin(a0) * radius;
            double x1 = cx + Math.cos(a1) * radius;
            double z1 = cz + Math.sin(a1) * radius;

            double i0 = cx + Math.cos(a0) * (radius - width);
            double j0 = cz + Math.sin(a0) * (radius - width);
            double i1 = cx + Math.cos(a1) * (radius - width);
            double j1 = cz + Math.sin(a1) * (radius - width);

            buf.vertex(mat, (float) i0, (float) cy, (float) j0).color(0.55f, 0.35f, 1.0f, 0.0f);
            buf.vertex(mat, (float) x0, (float) cy, (float) z0).color(0.9f, 0.75f, 1.0f, alpha);
            buf.vertex(mat, (float) x1, (float) cy, (float) z1).color(0.9f, 0.75f, 1.0f, alpha);
            buf.vertex(mat, (float) i1, (float) cy, (float) j1).color(0.55f, 0.35f, 1.0f, 0.0f);
        }
    }
}
