package dev.skyrend.fx;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class FirmamentFx {

    private FirmamentFx() {}

    /** 冲击波前沿：一圈向外扩散的紫焰 */
    public static void shockRing(ServerWorld world, Vec3d c, double radius) {
        if (radius < 1.0) return;
        int points = 96;
        for (int i = 0; i < points; i++) {
            double a = (i * Math.PI * 2.0) / points;
            double x = c.x + Math.cos(a) * radius;
            double z = c.z + Math.sin(a) * radius;

            world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
                x, c.y + 0.5, z, 1, 0.15, 0.5, 0.15, 0.04);

            if (i % 4 == 0) {
                world.spawnParticles(ParticleTypes.DRAGON_BREATH,
                    x, c.y + 1.2, z, 1, 0.1, 0.8, 0.1, 0.02);
            }
        }
    }

    /** 释放瞬间的爆点 */
    public static void burst(ServerWorld world, Vec3d c, double radius) {
        world.spawnParticles(ParticleTypes.END_ROD,
            c.x, c.y, c.z, 240, radius * 0.25, 8.0, radius * 0.25, 0.5);
        world.spawnParticles(ParticleTypes.DRAGON_BREATH,
            c.x, c.y, c.z, 120, radius * 0.2, 4.0, radius * 0.2, 0.2);
    }
}
