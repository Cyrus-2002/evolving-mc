package com.evolvingmc.item;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** 对变异体的额外伤害在 CombatEvents 中结算。 */
public class HunterBladeItem extends SwordItem {
    public HunterBladeItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    public static ItemAttributeModifiers createAttributes() {
        return SwordItem.createAttributes(net.minecraft.world.item.Tiers.NETHERITE, 4, -2.2F);
    }
}
