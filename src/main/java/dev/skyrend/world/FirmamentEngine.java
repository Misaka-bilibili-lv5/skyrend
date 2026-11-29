package dev.skyrend.world;

import dev.skyrend.fx.FirmamentFx;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class FirmamentEngine {

    public static final double RADIUS = 48.0;

    private static final List<ShockFront> ACTIVE = new ArrayList<>();
    private static final List<Field> FIELDS = new ArrayList<>();

    private FirmamentEngine() {}

    public static void castSkyfall(ServerPlayerEntity player, boolean transcendent) {
        ServerWorld world = player.getServerWorld();
        Vec3d c = player.getPos();

        if (transcendent) {
            for (int i = 0; i < 5; i++) {
                double a = (i * Math.PI * 2.0) / 5.0;
                double d = 18.0 + i * 9.0;
                Vec3d p = c.add(Math.cos(a) * d, 0, Math.sin(a) * d);
                ACTIVE.add(new ShockFront(world, p, RADIUS * 0.70));
            }
            FIELDS.add(new Field(world, c, Field.Kind.AFTERSHOCK, 620, RADIUS * 1.4));
        } else {
            ACTIVE.add(new ShockFront(world, c, RADIUS));
            FIELDS.add(new Field(world, c, Field.Kind.AFTERSHOCK, 320, RADIUS));
        }

        FirmamentFx.burst(world, c, RADIUS);
    }

    public static void castDomain(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        FIELDS.add(new Field(world, player.getPos(), Field.Kind.DOMAIN, 240, 26.0));
    }

    public static void tick(MinecraftServer server) {
        if (!ACTIVE.isEmpty()) {
            Iterator<ShockFront> it = ACTIVE.iterator();
            while (it.hasNext()) {
                ShockFront sf = it.next();
                if (!sf.tick()) it.remove();
            }
        }
        if (!FIELDS.isEmpty()) {
            Iterator<Field> it = FIELDS.iterator();
            while (it.hasNext()) {
                Field f = it.next();
                if (!f.tick()) it.remove();
            }
        }
    }
}
