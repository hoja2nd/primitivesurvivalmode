package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Native command packets, real sprint exhaustion, food, Peaceful and a fresh server after save/reopen. */
public final class TestHungerClientTest implements FabricClientGameTest {
    private static void check(boolean yes, String why) { if (!yes) throw new AssertionError(why); }
    private static void command(ClientGameTestContext c, String command) {
        c.runOnClient(mc -> mc.player.connection.sendCommand(command));
        c.waitTicks(4);
    }
    @Override public void runTest(ClientGameTestContext c) {
        TestWorldSave save;
        try (var world = c.worldBuilder().adjustSettings(ui -> {
            ui.setWorldType(ui.getNormalPresetList().getFirst()); ui.setSeed("42");
            ui.setName("Test hunger toggle"); ui.setAllowCommands(true); ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            save = world.getWorldSave();
            Consumer<Consumer<ServerPlayer>> server = a -> world.getServer().runOnServer(s -> a.accept(world.getConnection().getServerPlayer()));
            server.accept(p -> {
                p.setGameMode(GameType.SURVIVAL); p.teleportTo(.5, 301, .5);
                for (int x=-3; x<=3; x++) for (int z=-3; z<130; z++) p.level().setBlock(new BlockPos(x,300,z), Blocks.STONE.defaultBlockState(), 2);
                p.getFoodData().setFoodLevel(5); p.causeFoodExhaustion(40);
            });
            c.waitTicks(25);
            server.accept(p -> check(!TestingRules.naturalHunger(p) && p.getFoodData().getFoodLevel()==18, "Default still holds 18/20"));
            command(c, "primitive test hunger");
            command(c, "primitive test hunger on");
            server.accept(p -> check(TestingRules.naturalHunger(p), "Client command enables this player's natural hunger"));
            c.getInput().lookAt(0, 0);
            c.getInput().holdKey(o -> o.keyUp); c.getInput().holdKey(o -> o.keySprint);
            try { c.waitTicks(240); }
            finally { c.getInput().releaseKey(o -> o.keyUp); c.getInput().releaseKey(o -> o.keySprint); }
            server.accept(p -> {
                check(p.getZ()>40 && p.getFoodData().getFoodLevel()<18, "Real keyboard sprint spends food in Peaceful");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_TEST_HUNGER_SPRINT distance={} food={}",p.getZ()-.5,p.getFoodData().getFoodLevel());
            });
            c.takeScreenshot("hunger-drops-after-real-peaceful-sprint");
            for (var difficulty : Difficulty.values()) {
                command(c, "difficulty " + difficulty.name().toLowerCase(java.util.Locale.ROOT));
                server.accept(p -> {
                    p.removeAllEffects(); p.getFoodData().setFoodLevel(12); p.getFoodData().setSaturation(0);
                    ((dev.primitivesurvival.mixin.FoodDataAccessor)p.getFoodData()).primitive$exhaustion(0);
                    p.causeFoodExhaustion(4.1F);
                }); c.waitTicks(3);
                server.accept(p -> check(p.getFoodData().getFoodLevel()==11, "One native exhaustion cycle spends exactly one food in " + difficulty));
            }
            command(c, "difficulty peaceful");
            server.accept(p -> {
                p.getFoodData().setFoodLevel(12); p.getFoodData().setSaturation(2);
                ((dev.primitivesurvival.mixin.FoodDataAccessor)p.getFoodData()).primitive$exhaustion(0);
                p.causeFoodExhaustion(4.1F);
            }); c.waitTicks(40);
            server.accept(p -> {
                check(p.getFoodData().getFoodLevel()==12 && p.getFoodData().getSaturationLevel()==1, "Saturation is spent first and Peaceful no longer adds free food/saturation");
                p.getFoodData().setSaturation(0);
                new ItemStack(Items.APPLE).finishUsingItem(p.level(), p);
                check(p.getFoodData().getFoodLevel()==16 && p.getFoodData().getSaturationLevel()>0, "Native eating restores food normally");
            });
            command(c, "primitive test hunger off"); c.waitTicks(20);
            server.accept(p -> check(!TestingRules.naturalHunger(p) && p.getFoodData().getFoodLevel()==18 && p.getFoodData().getSaturationLevel()==0, "Off restores the original fixed state"));
            // The development tester uses the same behavior; the toggle must stay outside ordinary worlds.
            server.accept(p -> System.setProperty("primitive.profile", "dev"));
            command(c, "primitive test hunger on");
            server.accept(p -> check(TestingRules.naturalHunger(p), "Development profile supports the toggle too"));
            command(c, "primitive test hunger off");
            server.accept(p -> {
                System.clearProperty("primitive.profile");
                try {
                    p.getFoodData().setFoodLevel(9);
                    p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "primitive test hunger off");
                    check(p.getFoodData().getFoodLevel()==9 && !TestingRules.naturalHunger(p), "Ordinary worlds reject the test toggle without changing food");
                } finally { System.setProperty("primitive.profile", "survival"); }
            });
            command(c, "primitive test hunger on");
        }
        try (var world = save.open()) {
            c.waitTicks(25);
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                check(!TestingRules.naturalHunger(p) && p.getFoodData().getFoodLevel()==18, "Actual save/reopen restores fixed default without saving a toggle");
                check(p.level().getDifficulty()==Difficulty.PEACEFUL, "The hunger command never changes world difficulty");
            });
            c.takeScreenshot("hunger-fixed-again-after-save-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_TEST_HUNGER_CLIENT_OK default18=true realSprint=true fourDifficulties=true saturationFirst=true eating=true off=true dev=true ordinaryWorldUnaffected=true reopenResets=true");
    }
}
