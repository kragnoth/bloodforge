package com.kragnoth.bloodforge.client;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.metal.Drift;
import com.kragnoth.bloodforge.metal.Umbrella;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Umbrellas opening in the hand, hanging from the belt and carrying their owner down. */
public final class UmbrellaClient {
    private static final ContextKey<Worn> WORN = new ContextKey<>(Bloodforge.id("worn_umbrella"));

    private record Worn(ItemStackRenderState model, boolean open) {}

    private UmbrellaClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterConditionalItemModelPropertyEvent event) -> event.register(Bloodforge.id("umbrella_raised"), Raised.CODEC));
        modBus.addListener((RegisterRenderStateModifiersEvent event) -> event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                if (avatar instanceof Player player) state.setRenderData(WORN, worn(player));
            }
        }));
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> event.getSkins().forEach(skin -> {
            var renderer = event.getPlayerRenderer(skin);
            if (renderer != null) renderer.addLayer(new Layer(renderer));
        }));
    }

    private static Worn worn(Player player) {
        ItemStack stack = Drift.worn(player);
        if (stack.isEmpty()) return null;
        boolean open = Drift.open(player);
        ItemStack shown = stack.copy();
        shown.set(DataComponents.ITEM_MODEL, stack.typeHolder().unwrapKey().orElseThrow().identifier().withPath(path -> "worn/" + path + (open ? "_open" : "_rolled")));
        var model = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(model, shown, ItemDisplayContext.NONE, player);
        return new Worn(model, open);
    }

    private record Raised() implements ConditionalItemModelProperty {
        private static final MapCodec<Raised> CODEC = MapCodec.unit(new Raised());

        @Override
        public boolean get(ItemStack stack, ClientLevel level, LivingEntity owner, int seed, ItemDisplayContext context) {
            return owner != null && owner.getUseItem() == stack && Umbrella.raised(owner);
        }

        @Override
        public MapCodec<Raised> type() {
            return CODEC;
        }
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector nodes, int light, AvatarRenderState state, float yRot, float xRot) {
            Worn worn = state.getRenderData(WORN);
            if (worn == null || state.isInvisible) return;
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            if (worn.open) {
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
            worn.model.submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
    }
}
