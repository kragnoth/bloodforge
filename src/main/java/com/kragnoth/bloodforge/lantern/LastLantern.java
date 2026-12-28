package com.kragnoth.bloodforge.lantern;

import com.kragnoth.bloodforge.Deeds;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.entity.mob.IDaemonium;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.line.Essentia;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.List;
import java.util.Map;

/** Burns blood, vis or fuel while carried, does something different with each, and stops one fatal blow per filling. */
public final class LastLantern {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bloodforge.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Bloodforge.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Bloodforge.MOD_ID);

    static final TagKey<Fluid> BLOOD = TagKey.create(Registries.FLUID, Bloodforge.id("lantern_blood"));
    static final TagKey<Fluid> FUEL = TagKey.create(Registries.FLUID, Bloodforge.id("lantern_fuel"));


    public static final DataComponentType<SimpleFluidContent> FLUID = DataComponentType.<SimpleFluidContent>builder()
            .persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC).build();
    public static final DataComponentType<Integer> VIS = DataComponentType.<Integer>builder()
            .persistent(net.minecraft.util.ExtraCodecs.POSITIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    /** What it burned when it went out. */
    public static final DataComponentType<Flame> BURNT_OUT = DataComponentType.<Flame>builder().persistent(Flame.CODEC).networkSynchronized(Flame.STREAM_CODEC).build();
    public static final DataComponentType<Flame> FLAME = DataComponentType.<Flame>builder().persistent(Flame.CODEC).networkSynchronized(Flame.STREAM_CODEC).build();

    public static final DeferredItem<LanternItem> LANTERN = ITEMS.registerItem("last_lantern", LanternItem::new);
    public static final DeferredItem<Item> FRAME = ITEMS.registerSimpleItem("lantern_frame");
    public static final DeferredItem<SequencedAssemblyItem> UNFINISHED = ITEMS.registerItem("unfinished_last_lantern", SequencedAssemblyItem::new);
    static final DeferredBlock<LanternGlow> GLOW = BLOCKS.registerBlock("lantern_glow", LanternGlow::new,
            BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().air().lightLevel(state -> state.getValue(LanternGlow.LEVEL)));

    static final DeferredBlock<HeldLantern> HELD = BLOCKS.registerBlock("last_lantern", HeldLantern::new, BlockBehaviour.Properties.of().noLootTable().noOcclusion());

    private static final int REVEAL_RANGE = 24;
    private static final int DEMON_RANGE = 16;
    private static final int TAINT_RANGE = 24;
    private static final int SPAWN_RANGE = 48;
    private static final int RELIGHT_BLOOD = 1000;
    private static final Map<ResourceLocation, Integer> RELIGHT_ESSENTIA = Map.of(ResourceLocation.fromNamespaceAndPath("thaumaturge", "lux"), 8);

    static {
        COMPONENTS.register("lantern_fluid", () -> FLUID);

        COMPONENTS.register("lantern_vis", () -> VIS);
        COMPONENTS.register("lantern_burnt_out", () -> BURNT_OUT);
        COMPONENTS.register("lantern_flame", () -> FLAME);
    }

    private LastLantern() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().location().equals(Bloodforge.id("bloodforge")) && Feature.LAST_LANTERN.on()) {
                event.accept(FRAME.get());
                event.accept(LANTERN.get());
            }
        });
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new FluidHandlerItemStack(() -> FLUID, stack, LanternItem.FLUID_CAPACITY) {
                    @Override
                    public boolean isFluidValid(int tank, FluidStack fluid) {
                        return canFillFluidType(fluid);
                    }

                    @Override
                    public boolean canFillFluidType(FluidStack fluid) {
                        return (fluid.is(BLOOD) || fluid.is(FUEL)) && !container.has(VIS) && !container.has(BURNT_OUT);
                    }

                    @Override
                    protected void setFluid(FluidStack fluid) {
                        super.setFluid(fluid);
                        LanternItem.show(container);
                    }

                    @Override
                    protected void setContainerToEmpty() {
                        super.setContainerToEmpty();
                        LanternItem.show(container);
                    }
                }, LANTERN.get()));
        NeoForge.EVENT_BUS.addListener(LastLantern::tick);
        NeoForge.EVENT_BUS.addListener(LastLantern::calmDemons);
        NeoForge.EVENT_BUS.addListener(LastLantern::keepAway);
        NeoForge.EVENT_BUS.addListener(LastLantern::noPhantoms);
        NeoForge.EVENT_BUS.addListener(LastLantern::relight);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, LastLantern::save);
    }

    /** A lit lantern in hand or in a Curios slot, or else any lantern. */
    public static ItemStack carried(LivingEntity bearer) {
        ItemStack any = ItemStack.EMPTY;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = bearer.getItemInHand(hand);
            if (!stack.is(LANTERN)) continue;
            if (LanternItem.flame(stack).isLit()) return stack;
            if (any.isEmpty()) any = stack;
        }
        if (!ModList.get().isLoaded("curios")) return any;
        var worn = CuriosApi.getCuriosInventory(bearer).map(slots -> slots.findCurios(LANTERN.get())).orElse(List.of());
        for (SlotResult slot : worn) {
            if (LanternItem.flame(slot.stack()).isLit()) return slot.stack();
        }
        return any.isEmpty() && !worn.isEmpty() ? worn.getFirst().stack() : any;
    }

    public static boolean isBurning(@Nullable LivingEntity bearer, Flame flame) {
        return bearer != null && Feature.LAST_LANTERN.on() && LanternItem.flame(carried(bearer)) == flame;
    }

    private static boolean isNear(Level level, Vec3 at, Flame flame, int range) {
        for (Player player : level.players()) {
            if (!player.isSpectator() && player.position().closerThan(at, range) && isBurning(player, flame)) return true;
        }
        return false;
    }

    public static boolean holdsBackTaint(Level level, BlockPos pos) {
        return isNear(level, Vec3.atCenterOf(pos), Flame.VIS, TAINT_RANGE);
    }

    static boolean isLighting(ServerLevel level, BlockPos pos) {
        for (Player player : level.players()) {
            if (!player.isSpectator() && glowPos(player).equals(pos) && LanternItem.flame(carried(player)).isLit() && Feature.LAST_LANTERN.on()) return true;
        }
        return false;
    }

    private static BlockPos glowPos(Player player) {
        return BlockPos.containing(player.getEyePosition());
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !Feature.LAST_LANTERN.on()) return;
        ItemStack stack = carried(player);
        if (stack.isEmpty()) return;
        LanternItem.show(stack);
        Flame flame = LanternItem.flame(stack);
        if (!flame.isLit()) return;
        if (player.tickCount % 20 == 0) Deeds.done(player, "lit_lantern");
        ServerLevel level = player.serverLevel();
        BlockPos at = glowPos(player);
        BlockState air = level.getBlockState(at);
        if (air.is(GLOW) ? air.getValue(LanternGlow.LEVEL) != flame.light : air.isAir()) level.setBlock(at, GLOW.get().defaultBlockState().setValue(LanternGlow.LEVEL, flame.light), Block.UPDATE_CLIENTS);
        if (player.tickCount % flame.ticksPerUnit == 0 && !player.hasInfiniteMaterials()) LanternItem.burn(stack, 1);
        if (flame == Flame.BLOOD && player.tickCount % 20 == 0) bloodlight(level, player);
    }

    private static void bloodlight(ServerLevel level, Player player) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(REVEAL_RANGE))) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, true, false));
            if (mob instanceof IDaemonium && mob.closerThan(player, DEMON_RANGE)) {
                if (mob.getTarget() == player) mob.setTarget(null);
                Vec3 away = mob.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(DEMON_RANGE);
                if (mob instanceof Vex) mob.getMoveControl().setWantedPosition(mob.getX() + away.x, mob.getY(), mob.getZ() + away.z, 1);
                else mob.getNavigation().moveTo(mob.getX() + away.x, mob.getY(), mob.getZ() + away.z, 1.3);
            }
        }
    }

    private static void calmDemons(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof IDaemonium && isBurning(event.getNewAboutToBeSetTarget(), Flame.BLOOD)) event.setCanceled(true);
    }

    private static void keepAway(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || event.getEntity().getType().getCategory() != MobCategory.MONSTER) return;
        if (isNear(event.getLevel().getLevel(), event.getEntity().position(), Flame.FUEL, SPAWN_RANGE)) event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    private static void noPhantoms(PlayerSpawnPhantomsEvent event) {
        Player player = event.getEntity();
        if (Feature.LAST_LANTERN.on() && isNear(player.level(), player.position(), Flame.FUEL, SPAWN_RANGE)) event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
    }

    private static void save(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Feature.LAST_LANTERN.on()) return;
        ItemStack stack = carried(player);
        Flame flame = LanternItem.flame(stack);
        if (!flame.isLit()) return;
        event.setCanceled(true);
        Deeds.done(player, "saved_by_lantern");
        stack.remove(VIS);
        stack.remove(FLUID);
        stack.set(BURNT_OUT, flame);
        LanternItem.show(stack);
        player.setHealth(Math.min(4, player.getMaxHealth()));
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 0.6f);
        player.displayClientMessage(Component.translatable("message.bloodforge.lantern.saved"), true);
    }

    /** Each flame is lit again at its own source. */
    private static void relight(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        Flame burnt = stack.get(BURNT_OUT);
        if (burnt == null || !stack.is(LANTERN) || !Feature.LAST_LANTERN.on()) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        boolean here = switch (burnt) {
            case BLOOD -> level.getBlockEntity(pos) instanceof AraVitaeTile;
            case VIS -> level.getBlockEntity(pos) instanceof BlockEntityPedestal;
            case FUEL -> BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(pos)).isAtLeast(BlazeBurnerBlock.HeatLevel.FADING);
            default -> false;
        };
        if (!here) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(level instanceof ServerLevel server)) return;
        boolean paid = switch (burnt) {
            case BLOOD -> takeBlood(server, pos);
            case VIS -> takeEssentia(server, pos);
            default -> true;
        };
        if (!paid) {
            event.getEntity().displayClientMessage(Component.translatable("message.bloodforge.lantern.needs." + burnt.getSerializedName()), true);
            return;
        }
        stack.remove(BURNT_OUT);
        LanternItem.show(stack);
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
        event.getEntity().displayClientMessage(Component.translatable("message.bloodforge.lantern.relit"), true);
    }

    private static boolean takeBlood(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof AraVitaeTile altar) || altar.getMainTank() < RELIGHT_BLOOD) return false;
        altar.drainMainTank(RELIGHT_BLOOD);
        return true;
    }

    private static boolean takeEssentia(ServerLevel level, BlockPos pos) {
        return new Essentia(pos).take(level, RELIGHT_ESSENTIA, Vec3.atCenterOf(pos).add(0, 1, 0));
    }
}
