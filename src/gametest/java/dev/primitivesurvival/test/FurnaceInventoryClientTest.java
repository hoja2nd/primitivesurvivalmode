package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.MercenaryScreen;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.furnace.FurnaceInventoryMenu;
import dev.primitivesurvival.furnace.PrimitiveFurnaceMenu;
import dev.primitivesurvival.metallurgy.Facilities;
import dev.primitivesurvival.metallurgy.FacilityMenu;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.Mercenaries;
import dev.primitivesurvival.tribes.MercenaryMenu;
import dev.primitivesurvival.tribes.Tribes;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class FurnaceInventoryClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().adjustSettings(ui -> {
            ui.setName("Furnace inventory and torch interactions");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.PEACEFUL);
            ui.setAllowCommands(true);
        }).create()) {
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> onServer = action -> world.getServer().runOnServer(server -> action.accept(world.getConnection().getServerPlayer()));
            onServer.accept(player -> {
                player.setGameMode(GameType.SURVIVAL);
                dev.primitivesurvival.appearance.PlayerAppearance.accept(player, dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT);
                for (var pos : BlockPos.betweenClosed(-10, 220, -3, 10, 220, 10)) player.level().setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            });
            for (var block : List.of(Facilities.BLOCKS[Facilities.SMALL], Facilities.BLOCKS[Facilities.LARGE], Blocks.FURNACE)) {
                var pos = new BlockPos(block == Facilities.BLOCKS[Facilities.SMALL] ? -6 : block == Blocks.FURNACE ? 6 : 0, 221, 3);
                onServer.accept(player -> {
                    player.level().removeBlock(pos, false);
                    player.level().setBlock(pos, block.defaultBlockState(), 3);
                    player.teleportTo(pos.getX() + .5, 221, .5);
                    player.getInventory().clearContent();
                    player.getInventory().setItem(9, new ItemStack(Items.COPPER_INGOT));
                    var pouch = MaterialPouch.get(player);
                    pouch.clearContent();
                    pouch.setItem(0, new ItemStack(Items.COAL, 2));
                    pouch.setItem(53, new ItemStack(Items.RAW_IRON));
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Torches.ITEM));
                    player.inventoryMenu.broadcastChanges();
                });
                context.waitFor(mc -> mc.level.getBlockState(pos).is(block) && mc.player.getMainHandItem().is(Torches.ITEM));
                Revision2838ClientTest.aim(context, Vec3.atCenterOf(pos));
                context.getInput().pressMouse(3);
                context.waitTicks(6);
                onServer.accept(player -> {
                    var entity = (net.minecraft.world.Container) player.level().getBlockEntity(pos);
                    check(entity.isEmpty() && !player.level().getBlockState(pos).getValue(BlockStateProperties.LIT), "An actual torch click on an empty block leaves it cold and empty");
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.inventoryMenu.broadcastChanges();
                });
                context.waitFor(mc -> mc.player.getMainHandItem().isEmpty());
                context.waitTicks(4);
                context.getInput().pressMouse(3);
                context.waitFor(mc -> mc.player.containerMenu instanceof FurnaceInventoryMenu);
                onServer.accept(player -> PrimitiveSurvival.LOGGER.info("FURNACE2873_FIXTURE block={} menu={} slot9={} activeSlots={}",
                    player.level().getBlockState(pos), player.containerMenu.getClass().getSimpleName(), player.getInventory().getItem(9),
                    player.containerMenu.slots.stream().filter(net.minecraft.world.inventory.Slot::isActive).count()));
                int menuId = context.computeOnClient(mc -> mc.player.containerMenu.containerId);
                boolean furnace = context.computeOnClient(mc -> mc.player.containerMenu instanceof PrimitiveFurnaceMenu);
                int firstInventory = furnace ? 12 : 22;
                int firstPouch = firstInventory + 36;
                int fuel = furnace ? 2 : 10;
                context.runOnClient(mc->{
                    if(mc.player.containerMenu instanceof FacilityMenu m && !m.large())
                        check(m.getSlot(4).x==62&&m.getSlot(9).x==143,"Small hearth positions");
                });
                int input = context.computeOnClient(mc -> mc.player.containerMenu instanceof FacilityMenu facility && !facility.large() ? 4 : 0);
                context.waitFor(mc -> mc.player.containerMenu.getSlot(firstInventory).getItem().is(Items.COPPER_INGOT));
                click(context, firstInventory, ContainerInput.PICKUP);
                tab(context, "primitive.pouch");
                context.waitFor(mc -> mc.player.containerMenu.getCarried().isEmpty() && mc.player.containerMenu.getSlot(firstPouch + 1).getItem().is(Items.COPPER_INGOT));
                tab(context, "primitive.pouch");
                view(context, menuId, 1);
                context.runOnClient(mc -> {
                    var menu = mc.player.containerMenu;
                    check(menu.getCarried().isEmpty() && !menu.getSlot(firstInventory).isActive()
                        && menu.getSlot(firstPouch).isActive() && menu.getSlot(fuel).getItem().isEmpty(), "Only the lower slots switch and the cursor and furnace stay in place");
                });
                click(context, firstPouch, ContainerInput.PICKUP);
                click(context, fuel, ContainerInput.PICKUP);
                context.takeScreenshot("2873-" + block.getDescriptionId() + "-pouch-first-page");
                context.clickScreenButton("2");
                view(context, menuId, 2);
                click(context, firstPouch + 53, ContainerInput.QUICK_MOVE);
                context.waitFor(mc -> mc.player.containerMenu.getSlot(input).getItem().is(Items.RAW_IRON));
                click(context, input, ContainerInput.QUICK_MOVE);
                context.waitFor(mc -> mc.player.containerMenu.getSlot(firstPouch + 27).getItem().is(Items.RAW_IRON));
                tab(context, "primitive.inventory");
                view(context, menuId, 0);
                onServer.accept(player -> {
                    var menu = player.containerMenu;
                    var pouch = MaterialPouch.get(player);
                    check(menu.containerId == menuId && menu.getSlot(fuel).getItem().getCount() == 2
                        && pouch.getItem(0).isEmpty() && pouch.getItem(1).is(Items.COPPER_INGOT) && pouch.getItem(27).is(Items.RAW_IRON),
                        "Server slot contents after returning to inventory: fuel=" + menu.getSlot(fuel).getItem()
                            + " pouch=" + List.of(pouch.getItem(0), pouch.getItem(1), pouch.getItem(27)) + " menu=" + menu.containerId + "/" + menuId);
                });
                context.runOnClient(mc -> mc.player.closeContainer());
                context.waitFor(mc -> mc.gui.screen() == null);
                world.getServer().waitFor(server -> !(world.getConnection().getServerPlayer().containerMenu instanceof FurnaceInventoryMenu));
                onServer.accept(player -> {
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Torches.ITEM));
                    player.inventoryMenu.broadcastChanges();
                });
                context.waitFor(mc -> mc.player.getMainHandItem().is(Torches.ITEM));
                Revision2838ClientTest.aim(context, Vec3.atCenterOf(pos));
                context.getInput().pressMouse(3);
                context.waitFor(mc -> mc.level.getBlockState(pos).getValue(BlockStateProperties.LIT));
                onServer.accept(player -> check(player.getMainHandItem().is(Torches.ITEM), "The fueled block ignites and keeps the source torch"));
            }
            onServer.accept(player -> {
                var pos = new BlockPos(3, 221, 2);
                var npc = Tribes.TYPES.get("tribesman").create(player.level(), EntitySpawnReason.COMMAND);
                npc.setPos(Vec3.atBottomCenterOf(pos));
                npc.configure(UUID.randomUUID(), "woodland", pos, false);
                npc.setNoAi(true);
                player.level().addFreshEntity(npc);
                npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STONE_KNIFE));
                player.getInventory().add(new ItemStack(Minerals.GOLD_COIN, 64));
                MercenaryMenu.open(player, npc);
                check(player.containerMenu instanceof MercenaryMenu menu && menu.price() == Mercenaries.price(npc).total(), "The native hire menu still uses the authoritative total");
            });
            context.waitFor(mc -> mc.gui.screen() instanceof MercenaryScreen && mc.player.containerMenu instanceof MercenaryMenu menu
                && menu.state() == 0 && menu.price() > 0);
            context.waitTicks(1); // containerTick refreshes buttons after the menu data arrives.
            actions(context, List.of("primitive.mercenary.hire"));
            context.takeScreenshot("2873-mercenary-hire-total-price");
            tab(context, "primitive.mercenary.hire");
            context.waitFor(mc -> mc.player.containerMenu instanceof MercenaryMenu menu && menu.state() == 1);
            context.waitTicks(1);
            actions(context, List.of("primitive.mercenary.attack_only", "primitive.mercenary.defend", "primitive.mercenary.dismiss"));
            context.takeScreenshot("2873-mercenary-commands-after-hire");
        }
        PrimitiveSurvival.LOGGER.info("FURNACE2873_CLIENT_OK sameMenuThreeBlocks=true nativePouchPages=true cursorPreserved=true manualFuel=true torchFuelOnly=true hireTotal=true");
    }

    private static void view(ClientGameTestContext context, int menuId, int view) {
        context.waitFor(mc -> mc.player.containerMenu instanceof FurnaceInventoryMenu menu && menu.containerId == menuId && menu.inventoryView() == view);
    }

    private static void actions(ClientGameTestContext context, List<String> keys) {
        context.runOnClient(mc -> {
            var labels = keys.stream().map(key -> Component.translatable(key).getString()).toList();
            var visible = mc.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.visible).map(button -> button.getMessage().getString()).toList();
            check(visible.equals(labels), "Visible mercenary actions: " + visible + " expected: " + labels);
        });
    }

    private static void tab(ClientGameTestContext context, String label) {
        context.clickScreenButton(context.computeOnClient(mc -> Component.translatable(label).getString()));
    }

    private static void click(ClientGameTestContext context, int slot, ContainerInput input) {
        context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, input, mc.player));
        context.waitTicks(3);
    }

    private static void check(boolean valid, String reason) {
        if (!valid) throw new AssertionError(reason);
    }
}
