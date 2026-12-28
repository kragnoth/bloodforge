package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.blockentity.AlchemyArrayBlockEntity;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.blockentity.HellfireForgeBlockEntity;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.ritual.RitualRegistry;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.line.Essentia;
import com.kragnoth.bloodforge.rite.Duel;
import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.cultivar.api.genetics.Genome;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.crop.CropBlockEntity;
import com.kragnoth.cultivar.content.crop.CultivarSeedItem;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealPos;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTGolemParts;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.titammods.common.blockentities.SmelteryControllerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** One built scene for each of the main features, photographed at 1920x1080 without the interface. */
final class Scenes {
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final int FOV = 50;
    /** The first layer above the flat world's grass. */
    private static final int GROUND = -60;
    private static final double EYES = 1.62;
    private static final String[] ALLOYS = {"blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial"};

    static final BlockPos LANTERN = new BlockPos(1000, GROUND, 0);
    static final BlockPos ACOLYTE = new BlockPos(1300, GROUND, 0);
    static final BlockPos GARDEN = new BlockPos(1600, GROUND, 0);
    static final BlockPos SMELTERY = new BlockPos(1900, GROUND, 0);
    static final BlockPos SUIT = new BlockPos(2200, GROUND, 0);
    static final BlockPos WING = new BlockPos(2500, GROUND, 0);
    static final BlockPos GEARS = new BlockPos(2800, GROUND, 0);
    static final BlockPos INFUSION = new BlockPos(3100, GROUND, 0);

    private final Minecraft mc;
    private final BiConsumer<Integer, Runnable> step;
    private final Consumer<String> shot;

    private Scenes(Minecraft mc, BiConsumer<Integer, Runnable> step, Consumer<String> shot) {
        this.mc = mc;
        this.step = step;
        this.shot = shot;
    }

    static void plan(Minecraft mc, BiConsumer<Integer, Runnable> step, Consumer<String> shot) {
        new Scenes(mc, step, shot).all();
    }

    private void all() {
        int[] before = new int[3];
        step.accept(20, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
            before[0] = mc.options.fov().get();
            before[1] = mc.getWindow().getWidth();
            before[2] = mc.getWindow().getHeight();
            mc.options.fov().set(FOV);
            commands("gamerule send_command_feedback false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule random_tick_speed 0",
                    "gamerule spawn_mobs false", "weather clear", "gamemode spectator @p", "execute as @p run thaumaturge research all");
        });

        visit(LANTERN, 9500, 1.4, 3.9, 6.2, 0.4, 1.9, 0);
        step.accept(40, () -> server(Scenes::buildLine));
        step.accept(20, () -> server(Scenes::startLine));
        step.accept(22, () -> server(level -> loadLine(level, player(level))));
        take("last_lantern");

        visit(ACOLYTE, 13800, 4.6, 4.2, 3.4, 0.9, 2.1, 0.1);
        step.accept(130, () -> server(level -> buildAcolyte(level, player(level))));
        step.accept(60, () -> server(Scenes::startAcolyte));
        take("acolyte");

        visit(GARDEN, 1000, 3.6, 2.4, 1.2, 0, 0.75, -3.1);
        step.accept(60, () -> server(level -> buildGarden(level, player(level))));
        take("gardeners");

        visit(SMELTERY, 6000, 2.2, 3.4, 7.6, 1, 1.7, -1);
        step.accept(50, () -> server(Scenes::buildSmeltery));
        step.accept(50, () -> server(Scenes::fillSmeltery));
        BlockPos spout = SMELTERY.offset(1, 3, 1);
        boolean[] taken = {false};
        for (int cast = 0; cast < 3; cast++) {
            step.accept(0, () -> server(Scenes::cast));
            when(40, taken, () -> mc.level.getBlockEntity(spout) instanceof SpoutBlockEntity pouring && pouring.processingTicks >= 8 && pouring.processingTicks <= 11, "alloys");
        }
        step.accept(2, () -> {
            if (!taken[0]) shot.accept("alloys");
        });

        visit(SUIT, 18000, 1.8, 1.7, 4.3, 0.5, 1.1, 0.5);
        step.accept(60, () -> server(Scenes::buildSuit));
        take("empty_suit");

        visit(WING, 21000, 1.7, 3.6, 5.8, 8.5, 5.2, 8.5);
        step.accept(60, () -> {
            commands("difficulty easy", "place template bloodforge:eldritch_wing/guardian_hall " + WING.getX() + " " + WING.getY() + " " + WING.getZ());
            server(Scenes::closeWing);
        });
        double gamma = mc.options.gamma().get();
        step.accept(5, () -> mc.options.gamma().set(1.0));
        take("eldritch_wing");
        step.accept(5, () -> {
            mc.options.gamma().set(gamma);
            commands("difficulty peaceful");
        });

        visit(GEARS, 12300, 5.4, 5.4, 9.4, 0.3, 0.4, -0.6);
        step.accept(40, () -> server(Scenes::buildGears));
        step.accept(60, () -> server(level -> startGears(level, player(level))));
        take("ritual_gears");

        visit(INFUSION, 23300, 0.6, 3.5, 8.2, 1.5, 1.2, 0);
        step.accept(60, () -> server(Scenes::buildInfusion));
        step.accept(40, () -> server(level -> wakeMatrix(level, player(level))));
        step.accept(70, () -> server(level -> wakeMatrix(level, player(level))));
        take("infusion");

        step.accept(20, () -> {
            commands("gamerule advance_time true", "gamerule advance_weather true", "gamerule random_tick_speed 3", "gamerule spawn_mobs true", "time set noon", "gamemode creative @p");
            mc.options.fov().set(before[0]);
            size(before[1], before[2]);
            mc.options.hideGui = false;
        });
    }

    /** Goes to a scene first, so that its chunks are there and ticking when it's built. */
    private void visit(BlockPos scene, int time, double x, double y, double z, double toX, double toY, double toZ) {
        step.accept(60, () -> {
            size(WIDTH, HEIGHT);
            commands("time set " + time);
            double dx = toX - x, dy = toY - y, dz = toZ - z;
            double yaw = Math.toDegrees(Math.atan2(-dx, dz)), pitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
            commands("tp @p " + (scene.getX() + x) + " " + (scene.getY() + y - EYES) + " " + (scene.getZ() + z) + " " + yaw + " " + pitch);
        });
    }

    private void take(String name) {
        step.accept(2, () -> shot.accept(name));
    }

    /** Watches every tick and takes the picture once, when it's ready. */
    private void when(int ticks, boolean[] taken, BooleanSupplier ready, String name) {
        for (int i = 0; i < ticks; i++) {
            step.accept(0, () -> {
                if (taken[0] || !ready.getAsBoolean()) return;
                taken[0] = true;
                shot.accept(name);
            });
        }
    }

    /** The world is drawn at this size whatever the window's own is. */
    private void size(int width, int height) {
        mc.getWindow().setWidth(width);
        mc.getWindow().setHeight(height);
    }

    private void server(Consumer<ServerLevel> run) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            try {
                run.accept(server.overworld());
            } catch (Throwable e) {
                ClientShots.LOG.error("[shots] scene failed", e);
            }
        });
    }

    private void commands(String... lines) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), line);
        });
    }

    private static Player player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    static void buildLine(ServerLevel level) {
        Site site = new Site(level, LANTERN);
        site.room("minecraft:polished_andesite", "minecraft:bricks", "minecraft:stripped_spruce_log", -6, -4, 6, 5, 5);
        site.fill("minecraft:spruce_planks", -6, 5, -4, 6, 5, 5);
        site.fill("minecraft:stripped_spruce_log[axis=x]", -5, 4, -3, 5, 4, -3);
        site.fill("minecraft:glass_pane", -4, 1, -4, -2, 3, -4);
        site.fill("create:andesite_casing", -4, 0, 0, 5, 0, 0);
        site.put("create:andesite_casing", -4, 0, -1);
        site.put("create:shaft[axis=z]", -4, 1, 0);
        site.put("create:shaft[axis=z]", 4, 1, 0);
        BeltConnectorItem.createBelts(level, site.at(-4, 1, 0), site.at(4, 1, 0));
        site.put("create:creative_motor[facing=south]", -4, 1, -1);
        site.put("create:depot", 5, 1, 0);
        site.put("neovitae:alchemy_array", -2, 2, 0);
        site.put("minecraft:iron_chain[axis=y]", 0, 4, 0);
        site.put("neovitae:hellfire_forge", 0, 3, 0);
        site.put("thaumaturge:stone_arcane", 2, 0, 1);
        site.put("thaumaturge:pedestal_arcane", 2, 1, 1);
        site.entity(BlockEntityPedestal.class, 2, 1, 1).setItem(item("bloodforge:last_lantern"));
        site.fill("minecraft:spruce_slab[type=top]", 1, 1, -3, 4, 1, -3);
        String[] aspects = {"lux", "tenebrae", "victus", "praecantatio"};
        for (int i = 0; i < aspects.length; i++) site.jar(aspects[i], 1 + i, 2, -3);
        site.put("minecraft:barrel[facing=up]", -5, 0, -3);
        site.put("minecraft:barrel[facing=east]", -5, 0, -2);
        site.put("minecraft:potted_fern", -5, 1, -3);
        site.put("minecraft:azalea", 5, 0, -3, "minecraft:moss_block");
        site.put("minecraft:barrel[facing=up]", 4, 0, -3);
        site.put("minecraft:lantern[hanging=true]", -3, 4, 1);
        site.put("minecraft:lantern[hanging=true]", 3, 4, -1);
        site.put("minecraft:lantern", -5, 1, -2);
        site.trees(-16, -11, 8, -10);
    }

    static void startLine(ServerLevel level) {
        Site site = new Site(level, LANTERN);
        var motor = site.entity(CreativeMotorBlockEntity.class, -4, 1, -1);
        motor.generatedSpeed.setValue(32);
        if (belt(site).getDirectionAwareBeltMovementSpeed() < 0) motor.generatedSpeed.setValue(-32);
    }

    private static BeltBlockEntity belt(Site site) {
        return site.entity(BeltBlockEntity.class, -4, 1, 0).getControllerBE();
    }

    /** A lantern half a block short of each station, at the step that station does. */
    static void loadLine(ServerLevel level, Player player) {
        Site site = new Site(level, LANTERN);
        AnimaHelper.getAnima(player).add(AnimaTicket.create(100_000), 1_000_000);
        site.entity(AlchemyArrayBlockEntity.class, -2, 2, 0).setOwnerBinding(new Binding(player.getUUID(), player.getName().getString()));
        ItemStack gem = item("neovitae:spiritus_gem_greater");
        SpiritusHelper.fillSpiritus(gem, SpiritusType.RAW, 500, true);
        site.entity(HellfireForgeBlockEntity.class, 0, 3, 0).inv.setStackInSlot(HellfireForgeBlockEntity.GEM_SLOT, gem);
        for (int station = 2; station >= 0; station--) {
            ItemStack lantern = item("bloodforge:unfinished_last_lantern");
            int at = 15 + station;
            lantern.set(AllDataComponents.SEQUENCED_ASSEMBLY.get(), new SequencedAssembly(Bloodforge.id("last_lantern/assembly"), at, at / 24f));
            var carried = new TransportedItemStack(lantern);
            carried.beltPosition = carried.prevBeltPosition = 2 + station * 2;
            carried.insertedAt = 2 + station * 2;
            belt(site).getInventory().addItem(carried);
        }
    }

    static void buildAcolyte(ServerLevel level, Player player) {
        Site site = new Site(level, ACOLYTE);
        site.fill("minecraft:polished_deepslate", -7, -1, -7, 9, -1, 9);
        site.fill("minecraft:deepslate_bricks", -7, 0, -7, 9, 6, -7);
        site.fill("minecraft:deepslate_bricks", -7, 0, -7, -7, 6, 9);
        for (int i = -7; i <= 9; i += 4) {
            site.fill("minecraft:polished_blackstone_bricks", i, 0, -6, i, 6, -6);
            site.fill("minecraft:polished_blackstone_bricks", -6, 0, i, -6, 6, i);
        }
        site.fill("minecraft:dark_oak_planks", -7, 7, -7, 9, 7, 9);

        site.fill("minecraft:polished_blackstone_bricks", -2, 0, -2, 2, 0, 2);
        site.fill("neovitae:rune_blank", -1, 0, -3, 1, 0, 3);
        site.fill("neovitae:rune_blank", -3, 0, -1, 3, 0, 1);
        site.fill("minecraft:polished_blackstone_bricks", -1, 0, -2, 1, 0, 2);
        site.fill("minecraft:polished_blackstone_bricks", -2, 0, -1, 2, 0, 1);
        for (int x = -2; x <= 2; x += 4) for (int z = -2; z <= 2; z += 4) site.put("neovitae:rune_capacity", x, 0, z);
        site.fill("neovitae:rune_blank", -1, 1, -1, 1, 1, 1);
        site.put("neovitae:rune_speed", 1, 1, 0);
        site.put("neovitae:rune_speed", 0, 1, 1);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX() * 4, z = side.getStepZ() * 4;
            site.fill("minecraft:polished_blackstone_bricks", x, 0, z, x, 2, z);
            site.put("neovitae:blood_stained_glass", x, 3, z);
        }
        site.put("neovitae:ara_vitae[facing=south]", 0, 2, 0);

        site.fill("minecraft:polished_blackstone_bricks", 1, 0, -5, 2, 0, -5);
        site.fill("minecraft:polished_blackstone_bricks", -5, 0, -3, -5, 0, -2);
        site.chest("south", 1, 1, -5, item("minecraft:deepslate").copyWithCount(64), item("neovitae:tabula_rasa").copyWithCount(12));
        site.chest("south", 2, 1, -5, item("neovitae:tabula_robur").copyWithCount(8));
        site.chest("east", -5, 1, -2, item("neovitae:tabula_animata").copyWithCount(5));
        site.chest("east", -5, 1, -3);
        site.put("minecraft:barrel[facing=up]", 4, 0, -5);
        site.put("minecraft:potted_crimson_fungus", 4, 1, -5);
        site.put("minecraft:potted_crimson_roots", -5, 0, 4);
        site.put("minecraft:potted_warped_fungus", -4, 0, -4);
        for (int i = -5; i <= 7; i += 4) {
            site.put("minecraft:lantern[hanging=true]", i, 6, -5);
            site.put("minecraft:lantern[hanging=true]", -5, 6, i);
        }
        site.put("minecraft:red_candle[candles=4,lit=true]", -5, 0, -5);
        site.put("minecraft:red_candle[candles=3,lit=true]", -3, 0, -5);
        site.put("minecraft:red_candle[candles=3,lit=true]", 3, 0, 3);
        site.put("minecraft:red_candle[candles=2,lit=true]", 3, 0, -3);
        site.put("minecraft:red_candle[candles=2,lit=true]", -3, 0, 3);

        site.seal("acolyte", player, 4, -1, -2);
        site.golem(player, TTGolemParts.THAUMIUM.get(), item("neovitae:tabula_robur"), 1.7, 2, -0.1, 65);
        site.entity(AraVitaeTile.class, 0, 2, 0).addSacrificeEV(10_000, false);
    }

    /** By now the altar has seen its runes, so this turns into the next slate. */
    static void startAcolyte(ServerLevel level) {
        Site site = new Site(level, ACOLYTE);
        var altar = site.entity(AraVitaeTile.class, 0, 2, 0);
        altar.addSacrificeEV(10_000, false);
        altar.inv.setStackInSlot(0, item("neovitae:tabula_robur"));
        altar.checkAction();
    }

    static void buildGarden(ServerLevel level, Player player) {
        Site site = new Site(level, GARDEN);
        site.fill("minecraft:grass_block", -8, -1, -8, 8, -1, 5);
        site.fill("minecraft:mossy_stone_bricks", -8, 0, -7, 8, 0, -7);
        site.fill("minecraft:glass", -8, 1, -7, 8, 4, -7);
        for (int side = -8; side <= 8; side += 16) {
            site.fill("minecraft:mossy_stone_bricks", side, 0, -7, side, 0, 5);
            site.fill("minecraft:glass", side, 1, -7, side, 4, 5);
        }
        for (int x = -8; x <= 8; x += 4) {
            site.fill("minecraft:stripped_oak_log[axis=y]", x, 0, -7, x, 4, -7);
            site.fill("minecraft:stripped_oak_log[axis=z]", x, 5, -7, x, 5, 5);
        }
        for (int x = -7; x <= 7; x++) if (x % 4 != 0) site.fill("minecraft:glass", x, 5, -7, x, 5, 5);

        site.trees(-22, -14, 22, -13);
        site.trees(-15, -12, -14, 5);
        site.trees(14, -12, 15, 5);

        site.fill("minecraft:spruce_planks", -7, 0, -6, 7, 0, -4);
        site.fill("minecraft:water", -6, 0, -6, 6, 0, -6);
        site.fill("minecraft:dirt_path", -6, -1, -2, 6, -1, -1);
        site.put("minecraft:azalea", 0, 1, -5, "minecraft:moss_block");
        for (int side = -1; side <= 1; side += 2) {
            String species = side < 0 ? "sanguine_lily" : "aura_bloom";
            for (int out = 1; out <= 6; out++) site.trellis(species, out % 5 == 3 ? 2 : 3, side * out, 1, -5);
            for (int out = 3; out <= 6; out++) site.trellis(species, out == 5 ? 1 : 3, side * out, 0, -3);
            site.trellis(null, 0, side * 2, 0, -3);
            site.put("minecraft:lantern[hanging=true]", side * 4, 4, -4);
            site.put("minecraft:flowering_azalea", side * 7, 0, 1);
            site.put(side < 0 ? "minecraft:poppy" : "minecraft:cornflower", side * 5, 0, 0);
            site.put(side < 0 ? "minecraft:allium" : "minecraft:azure_bluet", side * 3, 0, 1);
            site.put("minecraft:short_grass", side * 4, 0, 1);
            site.put("minecraft:fern", side * 6, 0, 2);
        }
        site.chest("east", -7, 0, -1);
        site.put("minecraft:composter[level=5]", 7, 0, -1);
        site.put("minecraft:barrel[facing=up]", 7, 0, -2);

        site.put("minecraft:polished_andesite", 0, -1, -1);
        site.seal("gardener", player, 0, -1, -1);
        site.golem(player, TTGolemParts.WOOD.get(), CultivarSeedItem.of(site.genome("sanguine_lily"), true), -0.5, 0, -2.2, 20);
        site.golem(player, TTGolemParts.BRASS.get(), item("bloodforge:blood_meal"), 1.3, 0, -2, -70);
    }

    static void buildSmeltery(ServerLevel level) {
        Site site = new Site(level, SMELTERY);
        site.room("minecraft:polished_andesite", "minecraft:stone_bricks", "minecraft:stripped_dark_oak_log", -7, -6, 9, 4, 6);
        for (int z = -3; z <= 3; z += 3) site.fill("minecraft:stripped_dark_oak_log[axis=x]", -7, 6, z, 9, 6, z);

        site.fill("hephaestus:seared_bricks", -4, 0, -5, 0, 3, -1);
        site.fill("minecraft:air", -3, 1, -4, -1, 3, -2);
        site.fill("hephaestus:seared_glass", -3, 2, -1, -1, 3, -1);
        site.put("hephaestus:seared_fuel_tank", -3, 1, -1);
        site.put("hephaestus:seared_fuel_tank", -1, 1, -1);
        site.put("hephaestus:smeltery_controller[facing=south]", -2, 1, -1);
        site.put("hephaestus:seared_drain[facing=east]", 0, 3, -3);
        site.pour("minecraft:lava", 3000, -3, 1, -1);
        site.pour("minecraft:lava", 3000, -1, 1, -1);

        site.put("create:andesite_casing", 1, 0, 1);
        site.put("create:depot", 1, 1, 1);
        site.put("create:spout", 1, 3, 1);
        site.fill("create:fluid_pipe", 1, 3, -3, 1, 4, -3);
        site.fill("create:fluid_pipe", 1, 4, -2, 1, 4, 1);

        site.fill("minecraft:chiseled_stone_bricks", 3, 0, -3, 7, 0, -3);
        for (int i = 0; i < ALLOYS.length; i++) site.put("bloodforge:" + ALLOYS[i] + "_block", 3 + i, 1, -3);
        site.put("minecraft:lantern[hanging=true]", 4, 5, -3);
        site.put("minecraft:lantern[hanging=true]", 7, 5, -3);
        site.put("minecraft:lantern[hanging=true]", -5, 5, 0);
        site.put("minecraft:azalea", 8, 0, -5, "minecraft:moss_block");
        site.put("minecraft:azalea", -6, 0, 1, "minecraft:moss_block");
        site.put("minecraft:barrel[facing=up]", 8, 0, -1);
        site.put("minecraft:potted_fern", 8, 1, -1);
    }

    static void fillSmeltery(ServerLevel level) {
        Site site = new Site(level, SMELTERY);
        var smeltery = site.entity(SmelteryControllerBlockEntity.class, -2, 1, -1);
        for (String alloy : ALLOYS) fill(smeltery.fluidTank, "bloodforge:molten_" + alloy, 40_000);
        site.pour("bloodforge:molten_blood_steel", 1000, 1, 3, 1);
        site.entity(DepotBlockEntity.class, 1, 1, 1).setHeldItem(item("hephaestus:ingot_cast"));
    }

    /** With the last cast taken away, the spout pours again. */
    static void cast(ServerLevel level) {
        var depot = new Site(level, SMELTERY).entity(DepotBlockEntity.class, 1, 1, 1);
        BlockEntityBehaviour.get(depot, DepotBehaviour.TYPE).getProcessingOutputBuffer().setStackInSlot(0, ItemStack.EMPTY);
    }

    static void buildSuit(ServerLevel level) {
        Site site = new Site(level, SUIT);
        site.room("minecraft:deepslate_tiles", "minecraft:deepslate_bricks", "minecraft:polished_deepslate", -4, -4, 4, 6, 5);
        site.fill("minecraft:deepslate_tiles", -4, 5, -4, 4, 5, 6);
        site.fill("minecraft:chiseled_deepslate", -1, -1, -1, 1, -1, 1);
        site.put("minecraft:polished_deepslate", 0, -1, 0);
        site.fill("minecraft:bookshelf", -3, 0, -3, -2, 2, -3);
        site.fill("minecraft:bookshelf", 2, 0, -3, 3, 2, -3);
        site.fill("minecraft:polished_deepslate_slab[type=bottom]", -1, 0, -3, 1, 0, -3);
        site.put("minecraft:red_candle[candles=4,lit=true]", -3, 3, -3);
        site.put("minecraft:candle[candles=3,lit=true]", 3, 3, -3);
        site.put("minecraft:red_wall_banner[facing=south]", 0, 3, -3);
        site.put("minecraft:cobweb", -3, 4, -3);
        site.put("minecraft:potted_dead_bush", -3, 0, -1);
        site.put("minecraft:potted_wither_rose", 3, 0, -1);
        site.put("minecraft:moss_carpet", 2, 0, -2);
        site.put("minecraft:moss_carpet", -3, 0, 1);

        int[][] around = {{2, 0}, {-2, 0}, {0, -2}, {1, -1}, {-1, -1}, {1, 1}, {-1, 1}, {2, 2}, {-2, 2}};
        for (int i = 0; i < around.length; i++) {
            site.put("minecraft:" + (i % 3 == 0 ? "red_candle" : "candle") + "[candles=" + (1 + i % 4) + ",lit=true]", around[i][0], 0, around[i][1]);
        }
        site.put("neovitae:alchemy_array", 0, 0, 0);
        BlockPos middle = site.at(0, 0, 0);
        var stand = new ArmorStand(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5);
        stand.setYRot(-15);
        stand.setNoBasePlate(true);
        stand.setShowArms(true);
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < pieces.length; i++) stand.setItemSlot(Duel.WORN[i], item("creative_arsenal:night_choir_" + pieces[i]));
        level.addFreshEntity(stand);
    }

    /** Walls off the four doorways, and has the guardians hold still. */
    static void closeWing(ServerLevel level) {
        Site site = new Site(level, WING);
        site.fill("thaumaturge:eldritch_rock", 6, 2, -1, 10, 6, -1);
        site.fill("thaumaturge:eldritch_rock", 6, 2, 17, 10, 6, 17);
        site.fill("thaumaturge:eldritch_rock", -1, 2, 6, -1, 6, 10);
        site.fill("thaumaturge:eldritch_rock", 17, 2, 6, 17, 6, 10);
        for (int[] lamp : new int[][] {{5, 5, 9}, {8, 7, 5}, {12, 5, 12}, {13, 5, 7}, {8, 6, 13}}) site.put("minecraft:light[level=11]", lamp[0], lamp[1], lamp[2]);
        for (var guardian : level.getEntitiesOfClass(Mob.class, new AABB(Vec3.atLowerCornerOf(WING), Vec3.atLowerCornerOf(WING.offset(17, 13, 17))))) {
            guardian.setNoAi(true);
            face(guardian, guardian.getX(), guardian.getY(), guardian.getZ(), guardian.getZ() < WING.getZ() + 8 ? 70 : 125);
        }
    }

    static void buildGears(ServerLevel level) {
        Site site = new Site(level, GEARS);
        site.fill("minecraft:deepslate_tiles", -9, -1, -10, 9, -1, 9);
        site.fill("minecraft:polished_blackstone_bricks", -6, -1, -6, 6, -1, 6);
        site.fill("minecraft:deepslate_tiles", -4, -1, -4, 4, -1, 4);
        for (int i = -9; i <= 9; i++) {
            int high = Math.abs(i) % 4 == 1 ? 3 : i % 3 == 0 ? 1 : 2;
            site.fill("minecraft:mossy_stone_bricks", i, 0, -10, i, high - 1, -10);
            site.fill("minecraft:stone_bricks", -9, 0, i, -9, high - 1, i);
            site.fill("minecraft:stone_bricks", 9, 0, i, 9, high - 1, i);
        }
        site.trees(-28, -17, 20, -15);
        site.trees(-17, -14, -15, 12);
        site.fill("minecraft:stripped_dark_oak_log[axis=y]", -2, 0, -7, -2, 3, -7);
        site.fill("minecraft:stripped_dark_oak_log[axis=y]", 2, 0, -7, 2, 3, -7);
        site.fill("minecraft:stripped_dark_oak_log[axis=x]", -3, 4, -7, 3, 4, -7);
        site.put("create:peculiar_bell[attachment=ceiling,facing=north]", 0, 3, -7);

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 1 && Math.abs(z) == 1 || Math.abs(x) + Math.abs(z) == 2 && x * z == 0) site.put("neovitae:water_ritual_stone", x, 0, z);
                if (Math.abs(x) == 2 && Math.abs(z) == 2) site.put("neovitae:earth_ritual_stone", x, 0, z);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = side.getStepX(), z = side.getStepZ();
            site.put("neovitae:earth_ritual_stone", x * 3, 0, z * 3);
            site.put("create:creative_motor[facing=up]", x * 5, -1, z * 5);
            site.put("lineshaft:glyph_ring", x * 5, 0, z * 5);
        }
        site.put("neovitae:master_ritual_stone[facing=north]", 0, 0, 0);

        for (int x = -5; x <= 5; x += 10) {
            for (int z = -5; z <= 5; z += 10) {
                if (x > 0 && z > 0) continue;
                site.fill("minecraft:polished_blackstone_brick_wall", x, 0, z, x, 1, z);
                site.put("minecraft:lantern", x, 2, z);
            }
        }
        site.put("minecraft:flowering_azalea", -7, 0, -8, "minecraft:moss_block");
        site.put("minecraft:azalea", 7, 0, -8, "minecraft:moss_block");
        site.put("minecraft:azalea", -8, 0, -3, "minecraft:moss_block");
        site.put("minecraft:fern", -8, 0, -7, "minecraft:moss_block");
        site.put("minecraft:fern", 5, 0, -9, "minecraft:moss_block");
        site.put("minecraft:moss_carpet", -7, 0, -7);
        site.put("minecraft:moss_carpet", 8, 0, -8);
        site.put("minecraft:moss_carpet", -8, 0, 1);
    }

    static void startGears(ServerLevel level, Player player) {
        Site site = new Site(level, GEARS);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            site.entity(CreativeMotorBlockEntity.class, side.getStepX() * 5, -1, side.getStepZ() * 5).generatedSpeed.setValue(side.getAxis() == Direction.Axis.Z ? 16 : -32);
        }
        AnimaHelper.getAnima(player).add(AnimaTicket.create(100_000), 1_000_000);
        site.entity(MasterRitualStoneBlockEntity.class, 0, 0, 0).forceActivateRitual(RitualRegistry.getRitual("regeneration"), player);
    }

    static void buildInfusion(ServerLevel level) {
        Site site = new Site(level, INFUSION);
        site.room("thaumaturge:stone_arcane", "thaumaturge:stone_arcane_brick", "thaumaturge:greatwood", -7, -6, 9, 5, 6);
        site.fill("minecraft:glass_pane", -5, 2, -6, -3, 4, -6);
        site.fill("minecraft:glass_pane", 5, 2, -6, 7, 4, -6);
        for (int z = -3; z <= 3; z += 3) site.fill("thaumaturge:greatwood[axis=x]", -7, 6, z, 9, 6, z);

        site.trees(-18, -12, 20, -11);

        site.put("thaumaturge:pillar_arcane[facing=north]", -1, 0, -1);
        site.put("thaumaturge:pillar_arcane[facing=west]", -1, 0, 1);
        site.put("thaumaturge:pillar_arcane[facing=east]", 1, 0, -1);
        site.put("thaumaturge:pillar_arcane[facing=south]", 1, 0, 1);
        site.pedestal("thaumaturge:seal_use", 0, 0, 0);
        site.pedestal("neovitae:tabula_robur", 3, 0, 0);
        site.pedestal("neovitae:rune_blank", -3, 0, 0);
        site.pedestal("neovitae:tabula_rasa", 2, 0, 3);
        site.pedestal("minecraft:red_candle", -2, 0, -3);
        site.pedestal("minecraft:red_wool", -2, 0, 3);
        site.pedestal("minecraft:glass_bottle", 2, 0, -3);
        site.put("thaumaturge:infusion_matrix", 0, 2, 0);
        for (int side = -1; side <= 1; side += 2) {
            site.put("thaumaturge:candle_white", side * 4, 0, side * 2);
            site.put("thaumaturge:candle_white", side * 4, 0, side * -2);
        }

        site.fill("neovitae:rune_blank", 5, 0, -2, 7, 0, 0);
        site.put("neovitae:ara_vitae[facing=south]", 6, 1, -1);
        site.entity(AraVitaeTile.class, 6, 1, -1).addSacrificeEV(10_000, false);

        site.fill("minecraft:spruce_slab[type=top]", -1, 1, -5, 1, 1, -5);
        String[] aspects = {"victus", "humanus", "sensus"};
        for (int i = 0; i < aspects.length; i++) site.jar(aspects[i], i - 1, 2, -5);
        site.fill("minecraft:bookshelf", -6, 0, -5, -5, 1, -5);
        site.put("minecraft:potted_fern", -6, 2, -5);
        site.put("minecraft:azalea", 8, 0, -5, "minecraft:moss_block");
        site.put("thaumaturge:shimmerleaf", -6, 0, -2, "minecraft:grass_block");
        site.put("thaumaturge:shimmerleaf", -6, 0, -3, "minecraft:grass_block");
        site.put("minecraft:lantern[hanging=true]", -4, 5, -3);
        site.put("minecraft:lantern[hanging=true]", 4, 5, -3);
    }

    /** The first call wakes the matrix, the second starts the infusion. */
    static void wakeMatrix(ServerLevel level, Player player) {
        new Site(level, INFUSION).entity(BlockEntityInfusionMatrix.class, 0, 2, 0).onRightClick(level, player);
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalArgumentException("No item " + id)));
    }

    private static void fill(ResourceHandler<FluidResource> tank, String fluid, int amount) {
        var kind = BuiltInRegistries.FLUID.getOptional(Identifier.parse(fluid)).orElseThrow(() -> new IllegalArgumentException("No fluid " + fluid));
        try (Transaction tx = Transaction.openRoot()) {
            int filled = tank.insert(FluidResource.of(kind), amount, tx);
            tx.commit();
            if (filled < amount) ClientShots.LOG.warn("[shots] only {} of {} {} went in", filled, amount, fluid);
        }
    }

    private static void face(Mob mob, double x, double y, double z, float yaw) {
        mob.snapTo(x, y, z, yaw, 0);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
    }

    /** Blocks and what stands on them, counted from the middle of a scene. */
    private record Site(ServerLevel level, BlockPos origin) {
        BlockPos at(int x, int y, int z) {
            return origin.offset(x, y, z);
        }

        <T> T entity(Class<T> type, int x, int y, int z) {
            var found = level.getBlockEntity(at(x, y, z));
            if (!type.isInstance(found)) throw new IllegalStateException("Expected " + type.getSimpleName() + " at " + at(x, y, z) + ", found " + level.getBlockState(at(x, y, z)));
            return type.cast(found);
        }

        void put(String block, int x, int y, int z) {
            fill(block, x, y, z, x, y, z);
        }

        void put(String plant, int x, int y, int z, String soil) {
            put(soil, x, y - 1, z);
            put(plant, x, y, z);
        }

        void fill(String block, int x, int y, int z, int toX, int toY, int toZ) {
            BlockState state;
            try {
                state = BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), block, false).blockState();
            } catch (Exception e) {
                ClientShots.LOG.error("[shots] no block {}: {}", block, e.getMessage());
                return;
            }
            for (BlockPos pos : BlockPos.betweenClosed(at(x, y, z), at(toX, toY, toZ))) {
                level.setBlock(pos.immutable(), Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
            }
        }

        /** Open to the south, where the camera is. */
        void room(String floor, String wall, String post, int x, int z, int toX, int toZ, int high) {
            fill(floor, x, -1, z, toX, -1, toZ);
            fill(wall, x, 0, z, toX, high - 1, z);
            fill(wall, x, 0, z, x, high - 1, toZ);
            fill(wall, toX, 0, z, toX, high - 1, toZ);
            fill(post, x + 1, 0, z + 1, x + 1, high - 1, z + 1);
            fill(post, toX - 1, 0, z + 1, toX - 1, high - 1, z + 1);
        }

        /** A wood in the distance, to hide the flat land. */
        void trees(int x, int z, int toX, int toZ) {
            for (int i = x; i <= toX; i++) {
                for (int j = z; j <= toZ; j++) {
                    int high = 7 + Math.floorMod(i / 3 * 7 + j / 3 * 5, 4) + Math.floorMod(i * 3 + j, 2);
                    fill("minecraft:" + (Math.floorMod(i / 5 + j / 5, 3) == 0 ? "spruce" : "oak") + "_leaves[persistent=true]", i, 0, j, i, high, j);
                }
            }
        }

        void chest(String facing, int x, int y, int z, ItemStack... stacks) {
            put("minecraft:chest[facing=" + facing + "]", x, y, z);
            var chest = entity(ChestBlockEntity.class, x, y, z);
            for (int i = 0; i < stacks.length; i++) chest.setItem(i, stacks[i]);
        }

        void jar(String aspect, int x, int y, int z) {
            put("thaumaturge:jar_normal", x, y, z);
            level.getCapability(AspectCapabilities.CONTAINER, at(x, y, z), null).fill(Essentia.aspect(level, Identifier.fromNamespaceAndPath("thaumaturge", aspect)), 200);
        }

        void pedestal(String item, int x, int y, int z) {
            put("thaumaturge:pedestal_arcane", x, y, z);
            entity(BlockEntityPedestal.class, x, y, z).setItem(item(item));
        }

        void pour(String fluid, int amount, int x, int y, int z) {
            Scenes.fill(level.getCapability(Capabilities.Fluid.BLOCK, at(x, y, z), Direction.UP), fluid, amount);
        }

        Genome genome(String species) {
            return Genome.base(level.registryAccess().lookupOrThrow(CultivarRegistries.PLANT).getOrThrow(ResourceKey.<Plant>create(CultivarRegistries.PLANT, Bloodforge.id(species))));
        }

        void trellis(String species, int stage, int x, int y, int z) {
            put("minecraft:farmland[moisture=7]", x, y - 1, z);
            put("cultivar:timber_trellis", x, y, z);
            if (species != null) entity(CropBlockEntity.class, x, y, z).plant(genome(species), stage);
        }

        void seal(String name, Player player, int x, int y, int z) {
            Identifier id = Bloodforge.id(name);
            SealHandler.place(level, new SealPos(at(x, y, z), Direction.UP), id, GolemHelper.sealType(id).orElseThrow(), player);
        }

        /** It stands where it's put, with something in hand. */
        void golem(Player player, GolemMaterial material, ItemStack held, double x, double y, double z, float yaw) {
            var golem = TTEntities.THAUMATURGE_GOLEM.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            var parts = GolemProperties.createDefault().withHead(TTGolemParts.HEAD_SMART.get()).withArms(TTGolemParts.ARMS_FINE.get());
            face(golem, origin.getX() + x, origin.getY() + y, origin.getZ() + z, yaw);
            golem.setValidSpawn();
            golem.setOwner(player);
            golem.setProperties(parts.withMaterial(material));
            golem.finalizeSpawn(level, level.getCurrentDifficultyAt(origin), EntitySpawnReason.MOB_SUMMONED, null);
            golem.setNoAi(true);
            golem.hands().hold(held);
            level.addFreshEntity(golem);
        }
    }
}
