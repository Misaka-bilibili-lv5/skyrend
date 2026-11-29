package dev.skyrend.item;

import dev.skyrend.combat.VerdictDamage;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class VerdictOfFirmamentItem extends Item {

    public VerdictOfFirmamentItem(Settings settings) {
        super(settings);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        VerdictDamage.judge(target, attacker);
        return true;
    }
}