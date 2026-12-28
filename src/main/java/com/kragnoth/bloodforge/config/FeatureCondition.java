package com.kragnoth.bloodforge.config;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.conditions.ICondition;

public record FeatureCondition(Feature feature) implements ICondition {
    public static final MapCodec<FeatureCondition> CODEC = Feature.CODEC.fieldOf("feature").xmap(FeatureCondition::new, FeatureCondition::feature);

    @Override
    public boolean test(IContext context) {
        return feature.on();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
