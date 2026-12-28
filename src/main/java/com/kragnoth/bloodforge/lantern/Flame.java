package com.kragnoth.bloodforge.lantern;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** What the lantern burns: how long a unit of it lasts, and how brightly. */
public enum Flame implements StringRepresentable {
    NONE(0, 0, 0xFF55505E),
    BLOOD(24, 12, 0xFFD02A33),
    VIS(600, 12, 0xFFA66BE8),
    FUEL(120, 15, 0xFFFFB03A),
    /** It has stopped a fatal blow and must be lit again. */
    OUT(0, 0, 0xFF55505E);

    public static final Codec<Flame> CODEC = StringRepresentable.fromEnum(Flame::values);
    public static final StreamCodec<ByteBuf, Flame> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Flame::ordinal);

    public final int ticksPerUnit;
    public final int light;
    public final int color;

    Flame(int ticksPerUnit, int light, int color) {
        this.ticksPerUnit = ticksPerUnit;
        this.light = light;
        this.color = color;
    }

    public boolean isLit() {
        return light > 0;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
