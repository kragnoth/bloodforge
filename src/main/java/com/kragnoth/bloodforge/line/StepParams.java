package com.kragnoth.bloodforge.line;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public class StepParams extends ProcessingRecipeParams {
    public static final MapCodec<StepParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            codec(StepParams::new).forGetter(Function.identity()),
            Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("price").forGetter(params -> params.price),
            Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.POSITIVE_INT).optionalFieldOf("nearby", Map.of()).forGetter(params -> params.nearby),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("tier", 0).forGetter(params -> params.tier)
    ).apply(i, (params, price, nearby, tier) -> {
        params.price = Map.copyOf(price);
        params.nearby = Map.copyOf(nearby);
        params.tier = tier;
        return params;
    }));
    public static final StreamCodec<RegistryFriendlyByteBuf, StepParams> STREAM_CODEC = streamCodec(StepParams::new);

    /** What the step uses up: {@code neovitae:blood}, a kind of Spiritus, or aspects of essentia. */
    Map<ResourceLocation, Integer> price = Map.of();
    /** Blocks that have to stand around the station, and how many. They aren't used up. */
    Map<ResourceLocation, Integer> nearby = Map.of();
    /** The lowest tier of Hephaestus Forge that can do it. */
    int tier;

    @Override
    protected void encode(RegistryFriendlyByteBuf buffer) {
        super.encode(buffer);
        buffer.writeMap(price, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT);
        buffer.writeMap(nearby, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT);
        buffer.writeVarInt(tier);
    }

    @Override
    protected void decode(RegistryFriendlyByteBuf buffer) {
        super.decode(buffer);
        price = buffer.readMap(LinkedHashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT);
        nearby = buffer.readMap(LinkedHashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT);
        tier = buffer.readVarInt();
    }
}
