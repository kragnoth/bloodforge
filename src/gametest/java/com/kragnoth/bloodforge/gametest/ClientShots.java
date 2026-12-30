package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.Flame;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.kragnoth.cultivar.api.genetics.Genome;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.cultivar.content.crop.CropBlockEntity;
import com.kragnoth.cultivar.content.crop.CropModule;
import com.kragnoth.cultivar.content.field.FieldPlanting;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealPos;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.client.screen.research.EntryDetailScreen;
import com.leclowndu93150.thaumaturge.content.golem.SealGuiOpener;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.core.Direction;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** A client that photographs Bloodforge's items, recipe pages, blocks and rooms into its shots folder, then quits. */
@EventBusSubscriber(modid = Bloodforge.MOD_ID, value = Dist.CLIENT)
final class ClientShots {
    private record Step(int pause, Runnable run) {}

    static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final boolean ON = Boolean.getBoolean("bloodforge.shots");
    private static final String ONLY = System.getProperty("bloodforge.shots.only", "");
    private static final int GROUND = -61;
    private static boolean started;
    private static int wait = 20;

    private ClientShots() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (ON) mc.getToasts().clear();
        if (!ON || wait-- > 0) return;
        if (!started) {
            if (mc.getOverlay() != null || mc.screen == null) return;
            started = true;
            new File("shots").mkdirs();
            mc.createWorldOpenFlows().createFreshLevel("shots-" + System.currentTimeMillis(),
                    new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false), registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), mc.screen);
            wait = 60;
            return;
        }
        if (mc.player == null || mc.level == null) return;
        if (STEPS.isEmpty()) plan(mc);
        Step step = STEPS.poll();
        try {
            step.run.run();
        } catch (Throwable e) {
            LOG.error("[shots] step failed", e);
        }
        wait = step.pause;
    }

    private static void step(int wait, Runnable run) {
        STEPS.add(new Step(wait, run));
    }

    private static boolean wanted(String part) {
        return ONLY.isEmpty() || List.of(ONLY.split(",")).contains(part);
    }

    private static void plan(Minecraft mc) {
        List<Item> items = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Bloodforge.MOD_ID)).toList();
        step(1, () -> commands(mc, "gamerule sendCommandFeedback false", "time set noon", "weather clear", "execute as @p run thaumaturge research all"));
        if (wanted("items")) items(mc, items);
        if (wanted("jei")) JeiShots.plan(items, ClientShots::step, name -> shot(mc, name));
        if (ONLY.contains("steps")) JeiShots.steps(ClientShots::step, name -> shot(mc, name));
        if (wanted("world")) world(mc);
        if (wanted("hand")) hand(mc);
        if (wanted("gear")) gear(mc);
        if (wanted("umbrella") && Feature.UMBRELLAS.available()) umbrellas(mc);
        if (wanted("dig")) digging(mc);
        if (wanted("screens")) screens(mc);
        if (wanted("advancements")) advancements(mc);
        step(20, () -> mc.setScreen(null));
        step(Integer.MAX_VALUE, () -> {
            LOG.info("[shots] done");
            Runtime.getRuntime().halt(0);
        });
    }

    private static void advancements(Minecraft mc) {
        step(40, () -> commands(mc, "advancement grant @p from bloodforge:root", "advancement grant @p only bloodforge:metal/blood_steel"));
        step(20, () -> {
            var tree = mc.player.connection.getAdvancements();
            tree.setSelectedTab(tree.get(Bloodforge.id("root")), true);
            mc.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(tree));
        });
        step(5, () -> shot(mc, "advancements"));
    }

    private static void items(Minecraft mc, List<Item> items) {
        for (Item item : items) {
            for (Component line : new ItemStack(item).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL)) {
                if (line.getString().matches(".*\\b[a-z_]+\\.(bloodforge|hephaestus|thaumaturge)\\..*")) LOG.warn("[shots] untranslated: {} on {}", line.getString(), item);
            }
        }
        for (int page = 0; page * 54 < items.size(); page++) {
            var box = new SimpleContainer(54);
            for (int i = 0; i < 54 && page * 54 + i < items.size(); i++) box.setItem(i, new ItemStack(items.get(page * 54 + i)));
            String name = "items_" + page;
            step(10, () -> mc.setScreen(new ContainerScreen(ChestMenu.sixRows(0, mc.player.getInventory(), box), mc.player.getInventory(), Component.literal("Bloodforge"))));
            step(2, () -> shot(mc, name));
        }
    }

    private static void world(Minecraft mc) {
        step(5, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        });
        String[] blocks = {"blood_steel_block", "sanguine_thaumium_block", "auric_thaumium_block", "voidforged_block", "primordial_block", "tainted_loam", "demon_loam"};
        step(30, () -> {
            for (int i = 0; i < blocks.length; i++) commands(mc, "setblock " + i * 2 + " " + (GROUND + 1) + " 8 bloodforge:" + blocks[i]);
            look(mc, 6.5, GROUND + 2.5, 1.5, 0, 20);
        });
        step(2, () -> shot(mc, "blocks"));

        String[] fluids = {"molten_blood_steel_block", "molten_sanguine_thaumium_block", "molten_auric_thaumium_block", "molten_voidforged_block", "molten_primordial_block", "ichor_block"};
        step(30, () -> {
            commands(mc, "fill 38 " + GROUND + " 6 52 " + (GROUND + 1) + " 10 minecraft:stone");
            for (int i = 0; i < fluids.length; i++) commands(mc, "setblock " + (40 + i * 2) + " " + (GROUND + 1) + " 8 bloodforge:" + fluids[i]);
            look(mc, 45.5, GROUND + 5, 3.5, 0, 45);
        });
        step(2, () -> shot(mc, "fluids"));

        step(40, () -> server(mc, level -> {
            String[] species = {"sanguine_lily", "aura_bloom"};
            for (int i = 0; i < species.length; i++) {
                var plant = level.registryAccess().lookupOrThrow(CultivarRegistries.PLANT)
                        .getOrThrow(ResourceKey.<Plant>create(CultivarRegistries.PLANT, Bloodforge.id(species[i])));
                Genome genome = Genome.base(plant);
                int ripe = plant.value().matureStage();
                for (int stage = 0; stage < 4; stage++) {
                    int age = stage * ripe / 3;
                    BlockPos soil = new BlockPos(80 + stage + i * 5, GROUND, 6);
                    level.setBlockAndUpdate(soil, Blocks.FARMLAND.defaultBlockState());
                    FieldPlanting.plant(level, soil, genome, age, true, null);
                    BlockPos back = soil.south(3);
                    level.setBlockAndUpdate(back, Blocks.FARMLAND.defaultBlockState());
                    level.setBlockAndUpdate(back.above(), CropModule.TIMBER_TRELLIS.get().defaultBlockState());
                    if (level.getBlockEntity(back.above()) instanceof CropBlockEntity crop) crop.plant(genome, age);
                }
            }
        }));
        step(30, () -> look(mc, 84.5, GROUND + 1.6, 3, 0, 15));
        step(2, () -> shot(mc, "crops"));

        String[] rooms = {"crab_nest", "guardian_hall"};
        for (int i = 0; i < rooms.length; i++) {
            String room = rooms[i];
            int x = 200 + i * 100;
            step(60, () -> {
                look(mc, x - 6, GROUND + 22, -6, -45, 40);
            });
            step(60, () -> commands(mc, "place template bloodforge:eldritch_wing/" + room + " " + x + " " + (GROUND + 1) + " 0", "gamemode spectator @p"));
            step(2, () -> shot(mc, room + "_outside"));
            step(40, () -> look(mc, x + 3.5, GROUND + 4, 3.5, -45, 10));
            step(2, () -> shot(mc, room + "_inside"));
        }
        step(5, () -> mc.options.hideGui = false);
    }

    /** The alloys' suits on stands with a sword, on a child, and tools in the hand. */
    private static void gear(Minecraft mc) {
        String[] alloys = {"blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial"};
        step(5, () -> mc.setScreen(null));
        step(5, () -> commands(mc, "difficulty easy", "kill @e[type=minecraft:armor_stand]"));
        step(40, () -> {
            for (int i = 0; i < alloys.length; i++) {
                String a = "bloodforge:" + alloys[i] + "_";
                String suit = "ArmorItems:[{id:\"" + a + "boots\"},{id:\"" + a + "leggings\"},{id:\"" + a + "chestplate\"},{id:\"" + a + "helmet\"}],HandItems:[{id:\"" + a + (i % 2 == 0 ? "sword" : "destructor_hammer") + "\"},{}]";
                commands(mc, "summon minecraft:armor_stand " + (163.5 - i * 1.5) + " " + (GROUND + 1) + " 4.5 {ShowArms:1b,Rotation:[180f,0f]," + suit + "}",
                        "summon minecraft:husk " + (163.5 - i * 1.5) + " " + (GROUND + 1) + " 2.8 {IsBaby:1b,NoAI:1b,Silent:1b,Rotation:[180f,0f]," + suit + "}");
            }
            commands(mc, "effect give @p minecraft:night_vision infinite 0 true");
            look(mc, 160.5, GROUND + 1, -0.2, 0, 14);
            mc.options.hideGui = true;
        });
        step(2, () -> shot(mc, "gear_worn"));
        step(5, () -> mc.options.hideGui = false);
        for (String held : new String[] {"bloodforge:primordial_pickaxe", "bloodforge:voidforged_reinforced_hammer", "bloodforge:sentient_reinforced_hammer"}) {
            step(30, () -> commands(mc, "item replace entity @p weapon.mainhand with " + held, "give @p neovitae:raw_spiritus[neovitae:spiritus_amount=500.0]", "give @p neovitae:raw_spiritus[neovitae:spiritus_amount=500.0]"));
            step(2, () -> shot(mc, "gear_" + held.substring(11)));
        }
    }

    /** The outline of what goes: a furnace and obsidian in the wall stay out of it. */
    private static void digging(Minecraft mc) {
        step(5, () -> mc.setScreen(null));
        step(40, () -> look(mc, 181.5, GROUND + 1, 1.5, 0, 0));
        step(40, () -> {
            int y = GROUND + 1;
            commands(mc, "fill 178 " + y + " 4 184 " + (y + 4) + " 6 minecraft:stone", "setblock 182 " + (y + 1) + " 4 minecraft:furnace", "setblock 180 " + (y + 2) + " 4 minecraft:obsidian",
                    "effect give @p minecraft:night_vision infinite 0 true");
            look(mc, 181.5, y, 1.5, 0, 0);
            mc.options.hideGui = false;
        });
        for (String held : new String[] {"bloodforge:voidforged_hammer", "bloodforge:voidforged_destructor_hammer"}) {
            step(30, () -> commands(mc, "item replace entity @p weapon.mainhand with " + held));
            step(2, () -> shot(mc, "dig_" + held.substring(11)));
        }
        step(30, () -> mc.getSingleplayerServer().execute(() -> {
            var steel = com.titammods.hephaestus_tools.materials.MaterialId.of("hephaestus_tools", "netherite");
            var sledge = com.titammods.hephaestus_tools.tools.nbt.ToolStack.createTool(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("hephaestus_tools:sledge_hammer"))), java.util.List.of(steel, steel, steel, steel));
            mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, sledge);
        }));
        step(2, () -> shot(mc, "dig_sledge"));
    }

    private static void hand(Minecraft mc) {
        step(5, () -> mc.setScreen(null));
        step(20, () -> {
            mc.options.hideGui = false;
            commands(mc, "gamemode creative @p");
        });
        for (Flame flame : Flame.values()) {
            step(30, () -> {
                mc.getSingleplayerServer().execute(() -> {
                    ItemStack lantern = new ItemStack(LastLantern.LANTERN.get());
                    if (flame == Flame.VIS) lantern.set(LastLantern.VIS, 100);
                    if (flame == Flame.BLOOD || flame == Flame.FUEL) {
                        var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(flame == Flame.BLOOD ? "neovitae:essentia_vitae_source" : "hephaestus:molten_blaze"));
                        lantern.set(LastLantern.FLUID, SimpleFluidContent.copyOf(new FluidStack(fluid, 1000)));
                    }
                    lantern.set(LastLantern.FLAME, flame);
                    var player = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                    player.setItemInHand(InteractionHand.MAIN_HAND, lantern);
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(BuiltInRegistries.ITEM.get(Bloodforge.id("eldritch_key"))));
                });
                look(mc, 120.5, GROUND + 1, 0.5, 0, 0);
            });
            step(2, () -> shot(mc, "lantern_" + flame.name().toLowerCase()));
            step(10, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            step(2, () -> shot(mc, "lantern_" + flame.name().toLowerCase() + "_worn"));
            step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        }
        step(30, () -> {
            commands(mc, "time set midnight", "item replace entity @p weapon.offhand with air");
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            mc.getSingleplayerServer().execute(() -> {
                ItemStack lantern = new ItemStack(LastLantern.LANTERN.get());
                lantern.set(LastLantern.VIS, 100);
                lantern.set(LastLantern.FLAME, Flame.VIS);
                mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, lantern);
            });
        });
        step(2, () -> shot(mc, "lantern_night"));
        step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        step(5, () -> {
            commands(mc, "clear @p");
        });
    }

    /** Closed and open in both views, at the hip, and on the way down. */
    private static void umbrellas(Minecraft mc) {
        var first = net.minecraft.client.CameraType.FIRST_PERSON;
        step(5, () -> mc.setScreen(null));
        step(20, () -> {
            commands(mc, "difficulty peaceful", "gamemode creative @p", "clear @p", "time set noon", "effect give @p minecraft:night_vision infinite 0 true");
            look(mc, 220.5, GROUND + 1, 0.5, 0, 0);
        });
        for (String held : new String[] {"minecraft:iron_spear", "bloodforge:primordial_spear", "bloodforge:iron_umbrella", "bloodforge:wrenchbrella", "bloodforge:wrenchbrella_hook"}) {
            String name = "umbrella_" + held.substring(held.indexOf(':') + 1);
            step(30, () -> commands(mc, "item replace entity @p weapon.mainhand with " + held));
            for (boolean use : new boolean[] {false, true}) {
                for (var view : net.minecraft.client.CameraType.values()) {
                    step(12, () -> {
                        mc.options.setCameraType(view);
                        mc.options.keyUse.setDown(use);
                    });
                    step(2, () -> shot(mc, name + (use ? "_used_" : "_") + view.name().toLowerCase()));
                }
            }
            step(5, () -> mc.options.keyUse.setDown(false));
        }
        for (String worn : new String[] {"iron_umbrella", "wrenchbrella_hook"}) {
            step(20, () -> {
                commands(mc, "clear @p", "gamemode survival @p", "tp @p 220.5 " + (GROUND + 1) + " 0.5 0 0", "curios replace belt 0 @p with bloodforge:" + worn);
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            });
            step(2, () -> shot(mc, "umbrella_belt_" + worn));
            step(30, () -> commands(mc, "tp @p 220.5 " + (GROUND + 61) + " 0.5 0 0"));
            step(2, () -> shot(mc, "umbrella_drift_" + worn));
        }
        step(20, () -> {
            commands(mc, "gamemode creative @p");
            mc.options.setCameraType(first);
        });
    }

    private static void screens(Minecraft mc) {
        step(10, () -> mc.setScreen(new ConfigurationScreen(ModList.get().getModContainerById(Bloodforge.MOD_ID).orElseThrow(), null)));
        step(5, () -> shot(mc, "config"));
        step(10, () -> {
            for (var child : mc.screen.children()) if (child instanceof OptionsList list && press(list)) break;
        });
        step(2, () -> shot(mc, "config_features"));
        step(30, () -> server(mc, level -> {
            var player = level.getServer().getPlayerList().getPlayers().getFirst();
            int x = 0;
            for (String name : List.of("gardener", "breeder", "acolyte")) {
                SealPos pos = new SealPos(player.blockPosition().offset(x++ * 2, -1, 2), Direction.UP);
                SealHandler.place(level, pos, Bloodforge.id(name), GolemHelper.sealType(Bloodforge.id(name)).orElseThrow(), player);
            }
        }));
        for (int i = 0; i < 3; i++) {
            int seal = i;
            step(20, () -> server(mc, level -> {
                var player = level.getServer().getPlayerList().getPlayers().getFirst();
                SealGuiOpener.open(player, SealHandler.getSealEntity(level, new SealPos(player.blockPosition().offset(seal * 2, -1, 2), Direction.UP)));
            }));
            step(2, () -> shot(mc, "seal_" + seal));
        }
        for (String name : List.of("seal_gardener", "seal_breeder", "seal_acolyte", "blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial")) {
            step(10, () -> mc.setScreen(new EntryDetailScreen(mc.level.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY)
                    .getOrThrow(ResourceKey.create(IResearchEntry.REGISTRY_KEY, Bloodforge.id(name))), Bloodforge.id(name), null)));
            step(2, () -> shot(mc, "page_" + name));
        }
    }

    private static boolean press(ContainerEventHandler parent) {
        for (var child : parent.children()) {
            if (child instanceof Button button && button.active) {
                button.onPress();
                return true;
            }
            if (child instanceof ContainerEventHandler inner && press(inner)) return true;
        }
        return false;
    }

    private static void look(Minecraft mc, double x, double y, double z, int yaw, int pitch) {
        mc.player.getAbilities().flying = true;
        mc.player.onUpdateAbilities();
        commands(mc, "tp @p " + x + " " + y + " " + z + " " + yaw + " " + pitch);
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerLevel> run) {
        mc.getSingleplayerServer().execute(() -> {
            try {
                run.accept(mc.getSingleplayerServer().overworld());
            } catch (Throwable e) {
                LOG.error("[shots] server step failed", e);
            }
        });
    }

    private static void commands(Minecraft mc, String... lines) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), line);
        });
    }

    private static void shot(Minecraft mc, String name) {
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(new File("shots", name + ".png"));
        } catch (Exception e) {
            LOG.error("[shots] " + name, e);
        }
    }
}
