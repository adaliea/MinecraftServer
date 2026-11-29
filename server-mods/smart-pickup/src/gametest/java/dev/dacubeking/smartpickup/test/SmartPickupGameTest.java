package dev.dacubeking.smartpickup.test;

import dev.dacubeking.smartpickup.PlayerSettings;
import dev.dacubeking.smartpickup.SmartPickup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public class SmartPickupGameTest {
    /** Drops one item, lets the player touch it, and reports whether it was picked up. */
    private static boolean pickedUp(GameTestHelper h, ServerPlayer p, Item item) {
        ItemEntity e = h.spawnItem(item, new BlockPos(1, 2, 1));
        e.setNoPickUpDelay();
        int before = p.getInventory().clearOrCountMatchingItems(s -> s.is(item), true, 0, p.inventoryMenu.getCraftSlots());
        e.playerTouch(p);
        int after = p.getInventory().clearOrCountMatchingItems(s -> s.is(item), true, 0, p.inventoryMenu.getCraftSlots());
        boolean took = after > before;
        h.assertTrue(took == e.isRemoved(), "inventory and item entity disagree for " + item);
        if (!took) e.discard();
        return took;
    }

    private static ServerPlayer player(GameTestHelper h, boolean enabled) {
        @SuppressWarnings("removal") ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.getInventory().clearContent();
        p.setAttached(SmartPickup.SETTINGS, new PlayerSettings(enabled, true, List.of(), List.of()));
        return p;
    }

    @GameTest
    public void offPicksUpEverything(GameTestHelper h) {
        ServerPlayer p = player(h, false);
        h.assertTrue(pickedUp(h, p, Items.DIRT), "dirt should be picked up with the filter off");
        h.assertTrue(pickedUp(h, p, Items.ROTTEN_FLESH), "flesh should be picked up with the filter off");
        h.succeed();
    }

    @GameTest
    public void junkIsLeftBehind(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        h.assertFalse(pickedUp(h, p, Items.COBBLESTONE), "cobblestone is default junk");
        h.assertFalse(pickedUp(h, p, Items.ROTTEN_FLESH), "rotten flesh is default junk");
        h.assertFalse(pickedUp(h, p, Items.OAK_SAPLING), "saplings are junk via #minecraft:saplings");
        h.succeed();
    }

    @GameTest
    public void otherItemsArePickedUp(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        h.assertTrue(pickedUp(h, p, Items.DIAMOND), "diamond is not junk");
        h.assertTrue(pickedUp(h, p, Items.IRON_INGOT), "iron is not junk");
        h.assertTrue(pickedUp(h, p, Items.STONE), "plain stone is not junk");
        h.succeed();
    }

    @GameTest
    public void junkYouAlreadyCarryIsPickedUp(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        p.getInventory().add(new ItemStack(Items.COBBLESTONE, 3));
        h.assertTrue(pickedUp(h, p, Items.COBBLESTONE), "cobblestone already in the inventory");
        h.assertFalse(pickedUp(h, p, Items.DIRT), "dirt is still junk");
        h.succeed();
    }

    @GameTest
    public void sneakingPicksUpJunk(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        p.setShiftKeyDown(true);
        h.assertTrue(pickedUp(h, p, Items.DIRT), "sneaking picks up junk");
        p.setShiftKeyDown(false);
        h.assertTrue(pickedUp(h, p, Items.DIRT), "dirt is now carried");
        h.succeed();
    }

    @GameTest
    public void playerListsOverrideDefaults(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        p.setAttached(SmartPickup.SETTINGS, new PlayerSettings(true, true,
                List.of("minecraft:diamond"), List.of("minecraft:dirt", "minecraft:oak_sapling")));
        h.assertTrue(pickedUp(h, p, Items.DIRT), "dirt was taken off the junk list");
        h.assertTrue(pickedUp(h, p, Items.OAK_SAPLING), "oak sapling excepted from the sapling tag");
        h.assertFalse(pickedUp(h, p, Items.BIRCH_SAPLING), "other saplings are still junk");
        h.assertFalse(pickedUp(h, p, Items.DIAMOND), "diamond was added as junk");
        h.succeed();
    }

    @GameTest
    public void settingsSurviveSaveAndLoad(GameTestHelper h) {
        PlayerSettings s = new PlayerSettings(true, false, List.of("minecraft:diamond"), List.of("minecraft:dirt"));
        var json = PlayerSettings.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, s).getOrThrow();
        var back = PlayerSettings.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        h.assertTrue(s.equals(back), "codec round trip: " + json);
        h.succeed();
    }

    @GameTest
    public void commandsChangeTheLists(GameTestHelper h) {
        ServerPlayer p = player(h, false);
        var cmds = h.getLevel().getServer().getCommands();
        java.util.function.Consumer<String> run = c -> cmds.performPrefixedCommand(p.createCommandSourceStack(), c);
        run.accept("pickup on");
        h.assertTrue(p.getAttached(SmartPickup.SETTINGS).enabled(), "/pickup on");
        run.accept("pickup junk add diamond");
        h.assertFalse(pickedUp(h, p, Items.DIAMOND), "diamond added via command");
        run.accept("pickup junk remove dirt");
        h.assertTrue(pickedUp(h, p, Items.DIRT), "dirt removed via command");
        p.getInventory().clearContent();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.FEATHER));
        run.accept("pickup junk add hand");
        p.getInventory().clearContent();
        h.assertFalse(pickedUp(h, p, Items.FEATHER), "held feather added via command");
        run.accept("pickup junk reset");
        h.assertTrue(pickedUp(h, p, Items.DIAMOND), "reset restores defaults");
        p.getInventory().clearContent();
        h.assertFalse(pickedUp(h, p, Items.DIRT), "dirt is junk again after reset");
        run.accept("pickup off");
        h.assertTrue(pickedUp(h, p, Items.DIRT), "/pickup off");
        h.succeed();
    }
}
