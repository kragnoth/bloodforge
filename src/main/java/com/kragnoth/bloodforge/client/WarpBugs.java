package com.kragnoth.bloodforge.client;

import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import net.minecraft.client.Minecraft;

/** Half again as many bugs for each stage of warp, by the Confession Circle's marks. */
public final class WarpBugs {
    private static final int[] MARKS = {0, 10, 25, 50};

    private WarpBugs() {}

    public static int more(int count) {
        var player = Minecraft.getInstance().player;
        if (player == null) return count;
        var warp = WarpHelper.getWarp(player);
        int total = warp.get(WarpType.TEMPORARY) + warp.get(WarpType.NORMAL) + warp.get(WarpType.PERMANENT);
        int stage = 0;
        for (int mark : MARKS) if (total > mark) stage++;
        return Math.round(count * (1 + stage * 0.5f));
    }
}
