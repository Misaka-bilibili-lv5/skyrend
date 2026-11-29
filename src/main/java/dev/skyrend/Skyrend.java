package dev.skyrend;

import dev.skyrend.item.VerdictOfFirmamentItem;
import dev.skyrend.world.FirmamentEngine;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class Skyrend implements ModInitializer {
    public static final String MOD_ID = "skyrend";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    public static final Item VERDICT = Registry.register(
        Registries.ITEM,
        id("verdict_of_firmament"),
        new VerdictOfFirmamentItem(new Item.Settings()
            .maxCount(1)
            .fireproof()
            .rarity(Rarity.EPIC))
    );

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(VERDICT));
        ServerTickEvents.END_SERVER_TICK.register(FirmamentEngine::tick);
    }
}
