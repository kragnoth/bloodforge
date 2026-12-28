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
            Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("price").forGetter(params -> params.price)
    ).apply(i, (params, price) -> {
        params.price = Map.copyOf(price);
        return params;
    }));
    public static final StreamCodec<RegistryFriendlyByteBuf, StepParams> STREAM_CODEC = streamCodec(StepParams::new);

    /** What the step uses up: {@code neovitae:blood}, a kind of Spiritus, or aspects of essentia. */
    Map<ResourceLocation, Integer> price = Map.of();

    @Override
    protected void encode(RegistryFriendlyByteBuf buffer) {
        super.encode(buffer);
        buffer.writeMap(price, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT);
    }

    @Override
    protected void decode(RegistryFriendlyByteBuf buffer) {
        super.decode(buffer);
        price = buffer.readMap(LinkedHashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT);
    }
}
