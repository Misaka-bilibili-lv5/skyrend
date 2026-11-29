package dev.skyrend.item;

import dev.skyrend.client.FirmamentRenderer;
import dev.skyrend.combat.VerdictDamage;
import dev.skyrend.world.FirmamentEngine;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

public class VerdictOfFirmamentItem extends Item {

    public static final int CHARGE_TICKS = 30;
    public static final int MAX_CHARGE = 12;

    public VerdictOfFirmamentItem(Settings settings) { super(settings); }

    @Override public int getMaxUseTime(ItemStack stack, LivingEntity user) { return CHARGE_TICKS; }
    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.SPEAR; }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (user.isSneaking()) {
            if (world.isClient) {
                FirmamentRenderer.startDomain(user.getPos());
            } else if (user instanceof ServerPlayerEntity p) {
                FirmamentEngine.castDomain(p);
                world.playSound(null, p.getBlockPos(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 2.5f, 0.6f);
            }
            user.getItemCooldownManager().set(this, 240);
            return TypedActionResult.success(user.getStackInHand(hand));
        }
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        int charge = getCharge(stack);
        boolean transcendent = charge >= MAX_CHARGE;

        if (world.isClient) {
            FirmamentRenderer.start(user.getPos(), FirmamentEngine.RADIUS, transcendent);
        } else if (user instanceof ServerPlayerEntity p) {
            FirmamentEngine.castSkyfall(p, transcendent);
            p.getServerWorld().playSound(null, p.getBlockPos(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 5.0f, transcendent ? 0.35f : 0.5f);
            if (transcendent) {
                setCharge(stack, 0);
                p.getItemCooldownManager().set(this, 600);
            }
        }
        return stack;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        VerdictDamage.judge(target, attacker);
        int c = getCharge(stack);
        if (c < MAX_CHARGE) setCharge(stack, c + 1);
        return true;
    }

    public static int getCharge(ItemStack stack) {
        NbtComponent nbt = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (nbt == null) return 0;
        return nbt.copyNbt().getInt("charge");
    }

    public static void setCharge(ItemStack stack, int v) {
        NbtComponent base = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        NbtCompound nbt = base.copyNbt();
        nbt.putInt("charge", Math.max(0, v));
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
    }
}
