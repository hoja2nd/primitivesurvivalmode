package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.TabletScreens;
import dev.primitivesurvival.crafting.RecipeKnowledge;
import dev.primitivesurvival.crafting.RecipeLessons;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public final class RecipeTabletPeerClientTest implements FabricClientGameTest {
    private static final String GUEST = "TabletGuest2869";
    private static final Path PORT = Path.of("C:/Projects/PrimitiveSurvival/.local/revision2870-peer/latest-port.txt");
    private static final Path VERIFIED = PORT.resolveSibling("verified.txt");
    private static final BlockPos CHEST = new BlockPos(2, 301, 2);
    private static final RecipeLessons LESSON = RecipeLessons.LANTERN;

    @Override public void runTest(ClientGameTestContext context) {
        try {
            if ("guest".equals(System.getProperty("primitive.recipeTabletPeer"))) guest(context);
            else host(context);
        } catch (IOException | ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void host(ClientGameTestContext context) throws IOException {
        Files.copy(Path.of("..", "gameTest", "eula.txt"), Path.of("eula.txt"), StandardCopyOption.REPLACE_EXISTING);
        Files.deleteIfExists(VERIFIED);
        var properties = new Properties();
        try (var socket = new ServerSocket(0)) {
            properties.setProperty("server-port", Integer.toString(socket.getLocalPort()));
        }
        properties.setProperty("server-ip", "127.0.0.1");
        properties.setProperty("online-mode", "false");
        properties.setProperty("enforce-secure-profile", "false");
        properties.setProperty("max-players", "3");
        properties.setProperty("view-distance", "4");
        properties.setProperty("simulation-distance", "4");
        try (var dedicated = context.worldBuilder().createServer(properties); var connection = dedicated.connect()) {
            connection.waitForChunksRender();
            dedicated.runCommand("whitelist off");
            var tablet = LESSON.tablet();
            dedicated.runOnServer(server -> {
                var player = connection.getServerPlayer();
                var level = server.overworld();
                for (var pos : BlockPos.betweenClosed(0, 300, 0, 6, 300, 6)) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(CHEST, Blocks.CHEST.defaultBlockState(), 3);
                player.setGameMode(GameType.SURVIVAL);
                player.teleportTo(3.5, 301, 3.5);
                player.getInventory().setItem(0, tablet.copy());
            });
            context.waitFor(mc -> RecipeLessons.onTablet(mc.player.getMainHandItem()) == LESSON);
            readInHand(context);
            dedicated.waitFor(server -> RecipeKnowledge.hasLesson(connection.getServerPlayer(), LESSON), 300);
            context.runOnClient(mc -> mc.gui.screen().onClose());
            dedicated.runOnServer(server -> openChest(connection.getServerPlayer()));
            context.waitFor(mc -> mc.player.containerMenu instanceof ChestMenu);
            move(context, 54);
            dedicated.waitFor(server -> ItemStack.matches(chest(connection.getServerPlayer()).getItem(0), tablet), 300);
            context.runOnClient(mc -> mc.player.closeContainer());

            Files.createDirectories(PORT.getParent());
            Files.writeString(PORT, properties.getProperty("server-port"));
            dedicated.waitFor(server -> server.getPlayerList().getPlayerByName(GUEST) != null, 2400);
            dedicated.runOnServer(server -> {
                var guest = server.getPlayerList().getPlayerByName(GUEST);
                if (RecipeKnowledge.hasLesson(guest, LESSON)) throw new AssertionError("The second player starts without the lesson");
                guest.teleportTo(3.5, 301, 3.5);
                openChest(guest);
            });
            dedicated.waitFor(server -> {
                var guest = server.getPlayerList().getPlayerByName(GUEST);
                return guest != null && RecipeKnowledge.hasLesson(guest, LESSON)
                    && ItemStack.matches(guest.getMainHandItem(), tablet) && chest(guest).isEmpty();
            }, 900);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_SHARED_RECIPE_TABLET_OK independentClients=2 sameTablet=true nativeChest=true");
            Files.writeString(VERIFIED, "ok");
            dedicated.waitFor(server -> server.getPlayerList().getPlayerByName(GUEST) == null, 900);
        } finally {
            Files.deleteIfExists(PORT);
            Files.deleteIfExists(VERIFIED);
        }
    }

    private static void guest(ClientGameTestContext context) throws IOException, ReflectiveOperationException {
        context.runOnClient(mc -> {
            var field = mc.getClass().getDeclaredField("user");
            field.setAccessible(true);
            field.set(mc, new User(GUEST, UUID.randomUUID(), "FabricMC", Optional.empty(), Optional.empty()));
        });
        context.waitFor(mc -> Files.exists(PORT), 2400);
        var address = "127.0.0.1:" + Files.readString(PORT).strip();
        context.runOnClient(mc -> ConnectScreen.startConnecting(mc.gui.screen(), mc, ServerAddress.parseString(address),
            new ServerData("Shared recipe tablet test", address, ServerData.Type.OTHER), false, null));
        context.waitFor(mc -> mc.player != null && mc.player.containerMenu instanceof ChestMenu menu
            && RecipeLessons.onTablet(menu.getSlot(0).getItem()) == LESSON, 900);
        move(context, 0);
        context.waitFor(mc -> mc.player.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> RecipeLessons.onTablet(stack) == LESSON));
        context.runOnClient(mc -> {
            mc.player.closeContainer();
            for (int slot = 0; slot < 9; slot++) {
                if (RecipeLessons.onTablet(mc.player.getInventory().getItem(slot)) == LESSON) {
                    mc.player.getInventory().setSelectedSlot(slot);
                    return;
                }
            }
            throw new AssertionError("Shared tablet is missing from the receiving hotbar");
        });
        readInHand(context);
        context.takeScreenshot("2869-second-player-reads-the-same-tablet");
        context.waitFor(mc -> Files.exists(VERIFIED), 900);
        context.runOnClient(mc -> mc.disconnect(new TitleScreen(), false));
        context.waitFor(mc -> mc.level == null);
    }

    private static void readInHand(ClientGameTestContext context) {
        context.getInput().lookAt(0, -45);
        context.waitTicks(4);
        context.getInput().pressMouse(3);
        context.waitFor(mc -> mc.gui.screen() instanceof TabletScreens.Reader);
    }

    private static void move(ClientGameTestContext context, int slot) {
        context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player));
    }

    private static void openChest(ServerPlayer player) {
        player.openMenu(chest(player));
    }

    private static ChestBlockEntity chest(ServerPlayer player) {
        return (ChestBlockEntity) player.level().getBlockEntity(CHEST);
    }
}
