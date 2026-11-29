package dev.skyrend.world;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public class Field {

    public enum Kind { DOMAIN, AFTERSHOCK }

    private final ServerWorld world;
    private final Vec3d center;
    private final Kind kind;
    private final double radius;
    private int ticksLeft;
    private int t = 0;

    public Field(ServerWorld world, Vec3d center, Kind kind, int duration, double radius) {
        this.world = world;
        this.center = center;
        this.kind = kind;
        this.ticksLeft = duration;
        this.radius = radius;
    }

    public boolean tick() {
        ticksLeft--;
        t++;
        if (ticksLeft <= 0) return false;

        if (kind == Kind.DOMAIN) {
            if (t % 10 == 0) domainPulse();
        } else {
            if (t % 15 == 0) aftershockStrike(t / 15);
        }
        return true;
    }

    private void domainPulse() {
        Box box = new Box(
            center.x - radius, center.y - radius, center.z - radius,
            center.x + radius, center.y + radius, center.z + radius);

        List<LivingEntity> list = world.getEntitiesByClass(LivingEntity.class, box,
            e -> !(e instanceof PlayerEntity));

        for (LivingEntity e : list) {
            if (e.squaredDistanceTo(center) > radius * radius) continue;
            e.damage(world.getDamageSources().magic(), 6.0f);
            e.addVelocity(0, 0.05, 0);
            e.velocityModified = true;
        }

        for (int i = 0; i < 32; i++) {
            double a = hash2(i, 31) * Math.PI * 2.0;
            double d = hash2(i, 32) * radius;
            world.spawnParticles(ParticleTypes.DRAGON_BREATH,
                center.x + Math.cos(a) * d, center.y + 1, center.z + Math.sin(a) * d,
                1, 0.1, 0.4, 0.1, 0.01);
        }
    }

    private void aftershockStrike(int idx) {
        double a = hash2(idx, 21) * Math.PI * 2.0;
        double d = hash2(idx, 22) * radius;
        double x = center.x + Math.cos(a) * d;
        double z = center.z + Math.sin(a) * d;

        world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME,
            x, center.y + 1, z, 60, 1.6, 14.0, 1.6, 0.20);
        world.spawnParticles(ParticleTypes.END_ROD,
            x, center.y + 1, z, 30, 1.2, 18.0, 1.2, 0.30);

        Box box = new Box(x - 5, center.y - 6, z - 5, x + 5, center.y + 14, z + 5);
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box, e -> true)) {
            e.damage(world.getDamageSources().magic(), 10.0f);
        }
    }

    public static double hash2(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        return (h & 0xFFFF) / 65535.0;
    }
}
