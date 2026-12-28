package com.kragnoth.bloodforge.rite;

import com.kragnoth.bloodforge.Deeds;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.item.SpiritusCrystalItem;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.creativeengineering.content.armour.SuitArmorItem;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;

/** Fight a whole Arsenal suit, set bonus and all, to seat a Spiritus aspect in its chestplate. */
public final class EmptySuit extends Duel {
    private static final ResourceLocation ASPECT = Bloodforge.id("spiritus_aspect");
    private static final int BLOOD = 5000;

    private record Gift(Holder<Attribute> attribute, double amount, Operation operation) {}

    private final ArmorStand stand;
    private final ItemStack[] suit = new ItemStack[WORN.length];
    private final SpiritusType aspect;

    private EmptySuit(ServerLevel level, BlockPos circle, ArmorStand stand, SpiritusType aspect) {
        super(level, circle);
        this.stand = stand;
        this.aspect = aspect;
        for (int i = 0; i < WORN.length; i++) suit[i] = stand.getItemBySlot(WORN[i]).copy();
    }

    public static void register() {
        Duel.register();
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (begin(event.getEntity(), event.getItemStack(), event.getPos())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
            if (event.getTarget() instanceof ArmorStand && begin(event.getEntity(), event.getItemStack(), event.getTarget().blockPosition())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        });
    }

    private static Gift gift(SpiritusType aspect) {
        return switch (aspect) {
            case RAW -> new Gift(Attributes.ARMOR, 1, Operation.ADD_VALUE);
            case RUINA -> new Gift(Attributes.ATTACK_SPEED, 0.08, Operation.ADD_MULTIPLIED_BASE);
            case NIHILUM -> new Gift(Attributes.ATTACK_DAMAGE, 1, Operation.ADD_VALUE);
            case INVICTUS -> new Gift(Attributes.MAX_HEALTH, 2, Operation.ADD_VALUE);
            case VINDICTA -> new Gift(Attributes.MOVEMENT_SPEED, 0.05, Operation.ADD_MULTIPLIED_BASE);
        };
    }

    private static @Nullable String wholeSuit(ArmorStand stand) {
        String suit = null;
        for (var slot : WORN) {
            if (!(stand.getItemBySlot(slot).getItem() instanceof SuitArmorItem piece) || suit != null && !suit.equals(piece.suit)) return null;
            suit = piece.suit;
        }
        return suit;
    }

    private static boolean begin(Player who, ItemStack held, BlockPos circle) {
        if (!who.isSecondaryUseActive() || !Feature.EMPTY_SUIT.on() || !(held.getItem() instanceof SpiritusCrystalItem crystal) || !freeCircle(who.level(), circle)) return false;
        var stands = who.level().getEntitiesOfClass(ArmorStand.class, new AABB(circle));
        if (stands.isEmpty()) return false;
        if (!(who instanceof ServerPlayer player) || busy(player, circle)) return true;
        EmptySuit rite = new EmptySuit(player.serverLevel(), circle, stands.getFirst(), crystal.getSpiritusType());
        var anima = AnimaHelper.getAnima(player);
        if (peaceful(player.level())) {
            rite.say(player, "peaceful");
        } else if (wholeSuit(rite.stand) == null) {
            rite.say(player, "suit");
        } else if (anima.getCurrentEV() < BLOOD) {
            rite.say(player, "blood");
        } else {
            rite.open(player);
        }
        return true;
    }

    @Override
    protected void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.bloodforge.empty_suit." + key), true);
    }

    @Override
    protected boolean stillOn() {
        if (!Feature.EMPTY_SUIT.on() || stand.isRemoved()) return false;
        for (int i = 0; i < WORN.length; i++) {
            if (!ItemStack.isSameItemSameComponents(suit[i], stand.getItemBySlot(WORN[i]))) return false;
        }
        return true;
    }

    private boolean pay(ServerPlayer player) {
        var anima = AnimaHelper.getAnima(player);
        if (anima.getCurrentEV() < BLOOD) {
            say(player, "blood");
            return false;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack held = player.getInventory().getItem(slot);
            if (!(held.getItem() instanceof SpiritusCrystalItem crystal) || crystal.getSpiritusType() != aspect) continue;
            held.consume(1, player);
            anima.syphon(AnimaTicket.create(BLOOD));
            return true;
        }
        say(player, "crystal");
        return false;
    }

    /** The real suit stays on its stand; what fights is a copy that drops nothing. */
    @Override
    protected Mob raise(ServerPlayer player) {
        if (!pay(player)) return null;
        Mob foe = empty(player, Component.translatable("entity.bloodforge.empty_suit"), suit, ItemStack.EMPTY, 60, 9);
        setBonus(foe, wholeSuit(stand));
        foe.setHealth(foe.getMaxHealth());
        return foe;
    }

    private void setBonus(Mob foe, @Nullable String suit) {
        if (suit == null) return;
        var file = level.getServer().getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("creativeengineering", "arsenal/armour_sets/" + suit + ".json"));
        if (file.isEmpty()) return;
        try (var reader = file.get().openAsReader()) {
            int n = 0;
            for (JsonElement entry : GsonHelper.parse(reader).getAsJsonArray("bonuses")) {
                JsonObject bonus = entry.getAsJsonObject();
                for (JsonElement each : GsonHelper.getAsJsonArray(bonus, "attributes", new JsonArray())) {
                    JsonObject change = each.getAsJsonObject();
                    var attribute = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(GsonHelper.getAsString(change, "attribute"))).map(foe::getAttribute);
                    if (attribute.isEmpty()) continue;
                    Operation operation = switch (GsonHelper.getAsString(change, "operation", "add_value")) {
                        case "add_multiplied_base" -> Operation.ADD_MULTIPLIED_BASE;
                        case "add_multiplied_total" -> Operation.ADD_MULTIPLIED_TOTAL;
                        default -> Operation.ADD_VALUE;
                    };
                    attribute.get().addPermanentModifier(new AttributeModifier(Bloodforge.id("empty_suit/" + n++), GsonHelper.getAsDouble(change, "amount"), operation));
                }
                for (JsonElement each : GsonHelper.getAsJsonArray(bonus, "effects", new JsonArray())) {
                    JsonObject effect = each.getAsJsonObject();
                    BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(GsonHelper.getAsString(effect, "effect"))).ifPresent(type ->
                            foe.addEffect(new MobEffectInstance(type, MobEffectInstance.INFINITE_DURATION, GsonHelper.getAsInt(effect, "amplifier", 0), false, false)));
                }
            }
        } catch (Exception e) {
            LogUtils.getLogger().warn("Could not read the set bonus of {}", suit, e);
        }
    }

    @Override
    protected boolean won(ServerPlayer player) {
        if (!stillOn()) {
            say(player, "left");
            return false;
        }
        seat(stand.getItemBySlot(WORN[1]), aspect);
        Deeds.done(player, "beat_suit");
        say(player, "done");
        return false;
    }

    /** One aspect at a time: a new one takes the old one's place. */
    public static void seat(ItemStack chestplate, SpiritusType aspect) {
        var modifiers = ItemAttributeModifiers.builder();
        // A suit that was never changed keeps its armour in the item, and any modifiers set here would take its place.
        var set = chestplate.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (set.modifiers().isEmpty()) set = chestplate.getItem().getDefaultAttributeModifiers(chestplate);
        for (var entry : set.modifiers()) {
            if (!entry.modifier().is(ASPECT)) modifiers.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        Gift gift = gift(aspect);
        modifiers.add(gift.attribute, new AttributeModifier(ASPECT, gift.amount, gift.operation), EquipmentSlotGroup.CHEST);
        chestplate.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.build());
    }
}
