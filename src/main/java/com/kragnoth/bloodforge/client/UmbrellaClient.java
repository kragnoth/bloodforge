package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.metal.Drift;
import com.kragnoth.bloodforge.metal.Umbrella;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.List;

/** Umbrellas opening in the hand, hanging from the belt and carrying their owner down. */
public final class UmbrellaClient {
    private UmbrellaClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> umbrellas().forEach(item ->
                // half open for two ticks
                ItemProperties.register(item, Bloodforge.id("umbrella_raised"), (stack, level, holder, seed) ->
                        holder == null || holder.getUseItem() != stack || !Umbrella.raised(holder) ? 0 : holder.getTicksUsingItem() < 2 ? 0.5F : 1))));
        modBus.addListener((ModelEvent.RegisterAdditional event) -> umbrellas().forEach(item -> {
            event.register(model(item, false));
            event.register(model(item, true));
        }));
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> event.getSkins().forEach(skin -> {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new Layer(renderer));
        }));
    }

    private static List<Item> umbrellas() {
        return BuiltInRegistries.ITEM.stream().filter(item -> item instanceof Umbrella).toList();
    }

    /** The Wrenchbrella looks the same on the belt whichever end was last up. */
    private static ModelResourceLocation model(Item item, boolean open) {
        return ModelResourceLocation.standalone(BuiltInRegistries.ITEM.getKey(item).withPath(path -> "item/" + path.replace("_hook", "") + (open ? "_open" : "_in_hand")));
    }

    private static final class Layer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Layer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float swingAmount, float partial, float age, float yRot, float xRot) {
            if (player.isInvisible()) return;
            ItemStack worn = Drift.worn(player);
            if (worn.isEmpty()) return;
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            boolean open = Drift.open(player);
            if (open) {
                // the stick runs down the back, the canopy is just above the head
                pose.translate(0, -0.3F, 0.22F);
                pose.mulPose(Axis.XP.rotationDegrees(180));
                pose.scale(0.8F, 0.8F, 0.8F);
            } else {
                // on the left hip, point down and back
                pose.translate(0.3F, 0.72F, 0.12F);
                pose.mulPose(Axis.XP.rotationDegrees(35));
                pose.scale(0.42F, 0.42F, 0.42F);
            }
            Minecraft mc = Minecraft.getInstance();
            mc.getItemRenderer().render(worn, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(model(worn.getItem(), open)));
            pose.popPose();
        }
    }
}
