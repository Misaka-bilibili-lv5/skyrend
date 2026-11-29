package dev.skyrend.combat;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class VerdictDamage {
    private VerdictDamage() {}

    public static void judge(LivingEntity target, LivingEntity attacker) {
        if (target == null) return;
        if (target.getWorld().isClient()) return;
        if (!(attacker instanceof ServerPlayerEntity player)) return;
        if (target == player) return;

        for (Hand h : Hand.values()) {
            ItemStack st = target.getStackInHand(h);
            if (st.isOf(Items.TOTEM_OF_UNDYING)) {
                st.decrement(st.getCount());
            }
        }

        target.removeStatusEffect(StatusEffects.RESISTANCE);
        target.removeStatusEffect(StatusEffects.ABSORPTION);

        target.damage(player.getDamageSources().magic(), 1.0e6f);

        if (target.isAlive()) {
            EntityAttributeInstance inst = target.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
            if (inst != null) {
                inst.addTemporaryModifier(new EntityAttributeModifier(
                    Identifier.of("skyrend", "erasure"),
                    -inst.getValue() + 1.0,
                    EntityAttributeModifier.Operation.ADD_VALUE));
            }
            target.setHealth(0.0f);
        }
    }
}