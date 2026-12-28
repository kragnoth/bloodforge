package com.kragnoth.bloodforge.mixin.hephaestus;

import com.kragnoth.bloodforge.casting.Quenching;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.titammods.hephaestus_tools.tables.menu.ArsenalTableMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ArsenalTableMenu.class, remap = false)
abstract class ArsenalTableMenuMixin {
    @Shadow
    public abstract ItemStack input(int index);

    @ModifyExpressionValue(method = "preview", at = @At(value = "INVOKE", target = "Lcom/titammods/hephaestus_tools/tools/nbt/ToolStack;createTool(Lnet/minecraft/world/item/ItemStack;Ljava/util/List;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack bloodforge$quenched(ItemStack tool) {
        int quenched = 0;
        for (int i = 0; i < 4; i++) {
            if (input(i).has(Quenching.QUENCHED)) quenched++;
        }
        return Quenching.Tools.build(tool, quenched);
    }
}
