package dev.skyrend.world;

import dev.skyrend.fx.FirmamentFx;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ShockFront {

    private static final int SECTIONS_PER_TICK = 6;
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    private final ServerWorld world;
    private final Vec3d center;
    private final double maxRadius;
    private final List<long[]> pending = new ArrayList<>();
    private int cursor = 0;
    private double radius = 0;

    public ShockFront(ServerWorld world, Vec3d center, double maxRadius) {
        this.world = world;
        this.center = center;
        this.maxRadius = maxRadius;
        buildTargets();
    }

    private void buildTargets() {
        int minSecX = (int) Math.floor((center.x - maxRadius) / 16.0) - 1;
        int maxSecX = (int) Math.floor((center.x + maxRadius) / 16.0) + 1;
        int minSecZ = (int) Math.floor((center.z - maxRadius) / 16.0) - 1;
        int maxSecZ = (int) Math.floor((center.z + maxRadius) / 16.0) + 1;
        int bottom = world.getBottomSectionCoord();
        int top = world.getTopSectionCoord();

        List<double[]> scored = new ArrayList<>();
        for (int cx = minSecX; cx <= maxSecX; cx++) {
            for (int cz = minSecZ; cz <= maxSecZ; cz++) {
                for (int cy = bottom; cy < top; cy++) {
                    double sx = cx * 16.0 + 8;
                    double sy = cy * 16.0 + 8;
                    double sz = cz * 16.0 + 8;
                    double dx = sx - center.x;
                    double dy = sy - center.y;
                    double dz = sz - center.z;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d <= maxRadius + 16.0) {
                        scored.add(new double[]{d, cx, cy, cz});
                    }
                }
            }
        }
        scored.sort(Comparator.comparingDouble(a -> a[0]));
        for (double[] a : scored) {
            pending.add(new long[]{(long) a[1], (long) a[2], (long) a[3]});
        }
    }

    public boolean tick() {
        if (cursor >= pending.size()) return false;

        int end = Math.min(cursor + SECTIONS_PER_TICK, pending.size());

        long[] last = pending.get(end - 1);
        double dx = (last[0] * 16.0 + 8) - center.x;
        double dy = (last[1] * 16.0 + 8) - center.y;
        double dz = (last[2] * 16.0 + 8) - center.z;
        radius = Math.sqrt(dx * dx + dy * dy + dz * dz);

        FirmamentFx.shockRing(world, center, radius);

        for (int i = cursor; i < end; i++) {
            long[] t = pending.get(i);
            erase((int) t[0], (int) t[1], (int) t[2]);
        }

        cursor = end;
        return true;
    }

    public double getRadius() { return radius; }

    private void erase(int sectionX, int sectionY, int sectionZ) {
        int bx = sectionX << 4;
        int by = sectionY << 4;
        int bz = sectionZ << 4;
        BlockPos.Mutable pos = new BlockPos.Mutable();

        double r = radius;
        if (r <= 0) return;
        double r2 = (r + 16.0) * (r + 16.0);

        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    int wx = bx + x;
                    int wy = by + y;
                    int wz = bz + z;

                    double dx = wx + 0.5 - center.x;
                    double dy = wy + 0.5 - center.y;
                    double dz = wz + 0.5 - center.z;
                    double d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 > r2) continue;

                    double d = Math.sqrt(d2);

                    double warp =
                        (n3(wx * 0.06, wy * 0.06, wz * 0.06) - 0.5) * 16.0
                      + (n3(wx * 0.20, wy * 0.20, wz * 0.20) - 0.5) * 8.0
                      + (hash(wx, wy, wz) - 0.5) * 4.0;

                    if (d + warp > r) continue;

                    pos.set(wx, wy, wz);
                    if (world.getBlockState(pos).isAir()) continue;
                    world.setBlockState(pos, AIR, Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    private static double hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        return (h & 0xFFFF) / 65535.0;
    }

    private static double n3(double x, double y, double z) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);

        double c000 = hash(ix, iy, iz);
        double c100 = hash(ix + 1, iy, iz);
        double c010 = hash(ix, iy + 1, iz);
        double c110 = hash(ix + 1, iy + 1, iz);
        double c001 = hash(ix, iy, iz + 1);
        double c101 = hash(ix + 1, iy, iz + 1);
        double c011 = hash(ix, iy + 1, iz + 1);
        double c111 = hash(ix + 1, iy + 1, iz + 1);

        double x00 = c000 + (c100 - c000) * fx;
        double x10 = c010 + (c110 - c010) * fx;
        double x01 = c001 + (c101 - c001) * fx;
        double x11 = c011 + (c111 - c011) * fx;

        double y0 = x00 + (x10 - x00) * fy;
        double y1 = x01 + (x11 - x01) * fy;

        return y0 + (y1 - y0) * fz;
    }
}
