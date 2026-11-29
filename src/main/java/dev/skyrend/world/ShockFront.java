package dev.skyrend.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ShockFront {

    private static final int SECTIONS_PER_TICK = 2;
    private static final double JITTER = 4.0;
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
        double r2 = r * r;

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
                    double jitter = (hash(wx, wy, wz) - 0.5) * JITTER;
                    if (d + jitter > r) continue;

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
}
