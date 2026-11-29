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

    private FirmamentEngine() {}

    public static void castSkyfall(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d center = player.getPos();
        ACTIVE.add(new ShockFront(world, center, RADIUS));
        FirmamentFx.burst(world, center, RADIUS);
    }

    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        Iterator<ShockFront> it = ACTIVE.iterator();
        while (it.hasNext()) {
            ShockFront sf = it.next();
            if (!sf.tick()) it.remove();
        }
    }
}
