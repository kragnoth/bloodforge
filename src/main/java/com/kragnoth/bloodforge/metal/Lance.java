package com.kragnoth.bloodforge.metal;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;

/** What a spear needs to know, in the order Vanilla Backport's takes it. Kept apart from that mod, which may be missing. */
record Lance(Tier tier, float swing, float multiplier, float delay, float dismountTime, float dismountSpeed, float knockbackTime, float knockbackSpeed,
             float damageTime, float damageSpeed) {
    static final Lance WOODEN = new Lance(Tiers.WOOD, 0.65F, 0.7F, 0.75F, 5, 14, 10, 5.1F, 15, 4.6F);
    static final Lance COPPER = new Lance(Hammers.COPPER, 0.85F, 0.82F, 0.65F, 4, 9, 8.25F, 5.1F, 12.5F, 4.6F);
    static final Lance IRON = new Lance(Tiers.IRON, 0.95F, 0.95F, 0.6F, 2.5F, 8, 6.75F, 5.1F, 11.25F, 4.6F);
    static final Lance GOLDEN = new Lance(Tiers.GOLD, 0.95F, 0.7F, 0.7F, 3.5F, 10, 8.5F, 5.1F, 13.75F, 4.6F);
    static final Lance DIAMOND = new Lance(Tiers.DIAMOND, 1.05F, 1.075F, 0.5F, 3, 7.5F, 6.5F, 5.1F, 10, 4.6F);
    static final Lance NETHERITE = new Lance(Tiers.NETHERITE, 1.15F, 1.2F, 0.4F, 2.5F, 7, 5.5F, 5.1F, 8.75F, 4.6F);

    /** The same lance of another metal. */
    Lance of(Tier metal) {
        return new Lance(metal, swing, multiplier, delay, dismountTime, dismountSpeed, knockbackTime, knockbackSpeed, damageTime, damageSpeed);
    }

    /** As fast and as good a lance as a diamond spear, or a netherite one for the two strong alloys. */
    static Lance of(Alloy alloy) {
        return (alloy.strong() ? NETHERITE : DIAMOND).of(AlloyGear.material(alloy));
    }

    static Item.Properties props(Alloy alloy, Item.Properties props) {
        return alloy == Alloy.PRIMORDIAL ? props.fireResistant() : props;
    }
}
