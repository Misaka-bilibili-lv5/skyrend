package dev.skyrend.item;

import dev.skyrend.client.FirmamentRenderer;
import dev.skyrend.combat.VerdictDamage;
import dev.skyrend.world.FirmamentEngine;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

public class VerdictOfFirmamentItem extends Item {

    public static final int CHARGE_TICKS = 30;

    public VerdictOfFirmamentItem(Settings settings) { super(settings); }

    @Override public int getMaxUseTime(ItemStack stack, LivingEntity user) { return CHARGE_TICKS; }
    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.SPEAR; }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (world.isClient) {
            FirmamentRenderer.start(user.getPos(), FirmamentEngine.RADIUS);
        } else if (user instanceof ServerPlayerEntity p) {
            FirmamentEngine.castSkyfall(p);
            p.getServerWorld().playSound(null, p.getBlockPos(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 4.0f, 0.5f);
        }
        return stack;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        VerdictDamage.judge(target, attacker);
        return true;
    }
}
