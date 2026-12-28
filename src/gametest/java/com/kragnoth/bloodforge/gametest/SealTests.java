package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class SealTests {
    private SealTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("seals_exist", SealTests::exist);
    }

    private static void exist(GameTestHelper h) {
        for (String seal : List.of("gardener", "breeder", "acolyte")) {
            Golems.check(h, GolemHelper.sealType(Bloodforge.id(seal)).isPresent(), "no " + seal + " seal");
        }
        h.succeed();
    }
}
