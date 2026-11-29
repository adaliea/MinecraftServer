package dev.dacubeking.smartpickup;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Junk you don't already carry stays on the ground unless you sneak. Everything else is
 * picked up as normal. Off until a player turns it on with /pickup on.
 */
public final class SmartPickup implements ModInitializer {
    public static final String MOD_ID = "smartpickup";
    public static final Logger LOGGER = LoggerFactory.getLogger("Smart Pickup");

    private static final int HINT_INTERVAL_TICKS = 60;

    private static PickupConfig config = new PickupConfig();
    private static final Map<UUID, Long> lastHint = new HashMap<>();

    public static final AttachmentType<PlayerSettings> SETTINGS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(MOD_ID, "settings"),
            b -> b.persistent(PlayerSettings.CODEC).copyOnDeath().initializer(SmartPickup::defaults));

    private static PlayerSettings defaults() {
        return new PlayerSettings(config.enabledByDefault, config.hintsByDefault, java.util.List.of(), java.util.List.of());
    }

    @Override
    public void onInitialize() {
        config = PickupConfig.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, ctx, env) -> registerCommands(dispatcher, ctx));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> lastHint.remove(handler.player.getUUID()));
    }

    // --- Pickup rule ---------------------------------------------------------

    public static boolean shouldSkip(ServerPlayer player, ItemStack stack) {
        PlayerSettings s = player.getAttachedOrCreate(SETTINGS);
        if (!s.enabled() || player.isShiftKeyDown() || stack.isEmpty()) return false;
        if (!isJunk(s, stack)) return false;
        Item item = stack.getItem();
        if (player.getInventory().contains(have -> !have.isEmpty() && have.is(item))) return false;

        if (s.hints()) {
            long now = player.level().getGameTime();
            Long last = lastHint.get(player.getUUID());
            if (last == null || now - last >= HINT_INTERVAL_TICKS || now < last) {
                lastHint.put(player.getUUID(), now);
                player.sendOverlayMessage(Component.empty()
                        .append(stack.getHoverName().copy().withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(" is junk, sneak to pick it up").withStyle(ChatFormatting.GRAY)));
            }
        }
        return true;
    }

    private static boolean isJunk(PlayerSettings s, ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (s.removed().contains(id)) return false;
        for (String entry : junkEntries(s)) {
            if (entry.startsWith("#")) {
                Identifier tag = Identifier.tryParse(entry.substring(1));
                if (tag != null && stack.is(TagKey.create(Registries.ITEM, tag))) return true;
            } else if (entry.equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** Server defaults plus the player's own additions, in order. */
    private static Set<String> junkEntries(PlayerSettings s) {
        Set<String> all = new LinkedHashSet<>(config.defaultJunk);
        all.addAll(s.added());
        return all;
    }

    // --- Commands --------------------------------------------------------------

    private static void registerCommands(CommandDispatcher<CommandSourceStack> d, CommandBuildContext ctx) {
        d.register(Commands.literal("pickup")
                .executes(c -> status(c.getSource().getPlayerOrException(), c.getSource()))
                .then(Commands.literal("on").executes(c -> setEnabled(c, true)))
                .then(Commands.literal("off").executes(c -> setEnabled(c, false)))
                .then(Commands.literal("hints")
                        .then(Commands.literal("on").executes(c -> setHints(c, true)))
                        .then(Commands.literal("off").executes(c -> setHints(c, false))))
                .then(Commands.literal("junk")
                        .executes(c -> list(c.getSource().getPlayerOrException(), c.getSource()))
                        .then(Commands.literal("add")
                                .then(Commands.literal("hand").executes(c -> add(c, held(c))))
                                .then(Commands.argument("item", ItemArgument.item(ctx))
                                        .executes(c -> add(c, ItemArgument.getItem(c, "item").item().value()))))
                        .then(Commands.literal("remove")
                                .then(Commands.literal("hand").executes(c -> remove(c, held(c))))
                                .then(Commands.argument("item", ItemArgument.item(ctx))
                                        .executes(c -> remove(c, ItemArgument.getItem(c, "item").item().value()))))
                        .then(Commands.literal("reset").executes(SmartPickup::reset))));
    }

    private static Item held(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return c.getSource().getPlayerOrException().getMainHandItem().getItem();
    }

    private static void say(CommandSourceStack src, Component msg) {
        src.sendSuccess(() -> msg, false);
    }

    private static Component name(Item item) {
        return item.getName(new ItemStack(item)).copy().withStyle(ChatFormatting.WHITE);
    }

    private static int status(ServerPlayer p, CommandSourceStack src) {
        PlayerSettings s = p.getAttachedOrCreate(SETTINGS);
        say(src, Component.literal("Junk filter is ").withStyle(ChatFormatting.GRAY)
                .append(s.enabled() ? Component.literal("on").withStyle(ChatFormatting.GREEN)
                        : Component.literal("off").withStyle(ChatFormatting.RED))
                .append(Component.literal(". When on, junk you don't already carry stays on the ground"
                        + " unless you sneak. Everything else is picked up as usual.").withStyle(ChatFormatting.GRAY)));
        say(src, Component.literal(
                "/pickup on|off   /pickup junk (list)   /pickup junk add|remove <item|hand>"
                        + "   /pickup junk reset   /pickup hints on|off").withStyle(ChatFormatting.DARK_GRAY));
        return 1;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> c, boolean on) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        p.setAttached(SETTINGS, p.getAttachedOrCreate(SETTINGS).withEnabled(on));
        say(c.getSource(), Component.literal(on
                ? "Junk filter on. Sneak to pick up junk; /pickup junk shows the list."
                : "Junk filter off. You pick up everything again.").withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int setHints(CommandContext<CommandSourceStack> c, boolean on) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        p.setAttached(SETTINGS, p.getAttachedOrCreate(SETTINGS).withHints(on));
        say(c.getSource(), Component.literal("Junk hints " + (on ? "on." : "off.")).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int list(ServerPlayer p, CommandSourceStack src) {
        PlayerSettings s = p.getAttachedOrCreate(SETTINGS);
        MutableComponent out = Component.literal("Your junk list: ").withStyle(ChatFormatting.GRAY);
        boolean first = true;
        for (String entry : junkEntries(s)) {
            if (s.removed().contains(entry)) continue;
            if (!first) out.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
            first = false;
            out.append(describe(entry));
        }
        if (first) out.append(Component.literal("(empty)").withStyle(ChatFormatting.DARK_GRAY));
        say(src, out);
        if (!s.removed().isEmpty()) {
            MutableComponent ex = Component.literal("Never junk: ").withStyle(ChatFormatting.GRAY);
            first = true;
            for (String id : s.removed()) {
                if (!first) ex.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                first = false;
                ex.append(describe(id));
            }
            say(src, ex);
        }
        return 1;
    }

    private static Component describe(String entry) {
        if (entry.startsWith("#")) {
            String tag = entry.substring(1).replace("minecraft:", "");
            return Component.literal("any " + tag.replace('_', ' ')).withStyle(ChatFormatting.WHITE);
        }
        Identifier id = Identifier.tryParse(entry);
        if (id != null) {
            var item = BuiltInRegistries.ITEM.getOptional(id);
            if (item.isPresent()) return name(item.get());
        }
        return Component.literal(entry).withStyle(ChatFormatting.WHITE);
    }

    private static int add(CommandContext<CommandSourceStack> c, Item item) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PlayerSettings s = p.getAttachedOrCreate(SETTINGS);
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (item == net.minecraft.world.item.Items.AIR) {
            c.getSource().sendFailure(Component.literal("Hold the item, or name it: /pickup junk add <item>"));
            return 0;
        }
        Set<String> added = s.addedSet(), removed = s.removedSet();
        removed.remove(id);
        PlayerSettings without = s.withLists(added, removed);
        if (!isJunk(without, new ItemStack(item))) added.add(id);
        p.setAttached(SETTINGS, s.withLists(added, removed));
        say(c.getSource(), Component.empty().append(name(item))
                .append(Component.literal(" is now junk.").withStyle(ChatFormatting.GRAY)));
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> c, Item item) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PlayerSettings s = p.getAttachedOrCreate(SETTINGS);
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (item == net.minecraft.world.item.Items.AIR) {
            c.getSource().sendFailure(Component.literal("Hold the item, or name it: /pickup junk remove <item>"));
            return 0;
        }
        Set<String> added = s.addedSet(), removed = s.removedSet();
        added.remove(id);
        // Still junk through the defaults or a tag? Then record an exception.
        if (isJunk(s.withLists(added, removed), new ItemStack(item))) removed.add(id);
        p.setAttached(SETTINGS, s.withLists(added, removed));
        say(c.getSource(), Component.empty().append(name(item))
                .append(Component.literal(" is no longer junk.").withStyle(ChatFormatting.GRAY)));
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        PlayerSettings s = p.getAttachedOrCreate(SETTINGS);
        p.setAttached(SETTINGS, s.withLists(Set.of(), Set.of()));
        say(c.getSource(), Component.literal("Junk list reset to the server default.").withStyle(ChatFormatting.GRAY));
        return 1;
    }
}
