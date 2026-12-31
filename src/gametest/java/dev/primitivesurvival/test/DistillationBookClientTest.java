package dev.primitivesurvival.test;

import dev.primitivesurvival.appearance.AppearanceProfile;
import dev.primitivesurvival.appearance.PlayerAppearance;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class DistillationBookClientTest implements FabricClientGameTest {
    private static final BlockPos POS = new BlockPos(0, 221, 3);
    private static final String MERCURY = "primitive_survival:distill_mercury";

    private static void filter(ClientGameTestContext c, boolean enabled) {
        c.runOnClient(mc -> {
            var screen = mc.gui.screen();
            var box = screen.children().stream().filter(Checkbox.class::isInstance)
                .map(Checkbox.class::cast).findFirst().orElseThrow();
            if (box.selected() != enabled) {
                var click = new MouseButtonEvent(box.getX()+5,box.getY()+5,new MouseButtonInfo(1,0));
                screen.mouseClicked(click,false);
                screen.mouseReleased(click);
            }
        });
    }

    private static void search(ClientGameTestContext c, String text) {
        c.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
            .map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
    }

    private static void expectCard(ClientGameTestContext c, String label, boolean visible) {
        c.waitFor(mc -> mc.gui.screen().children().stream().anyMatch(widget ->
            widget instanceof Button button && button.getWidth()==22 && button.getHeight()==22
                && button.getMessage().getString().equals(label)) == visible);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().adjustSettings(ui -> {
            ui.setName("Metal distillation book");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                PlayerAppearance.accept(p, AppearanceProfile.DEFAULT);
                for (var pos : BlockPos.betweenClosed(-3,220,-3,3,220,5))
                    p.level().setBlock(pos,Blocks.STONE.defaultBlockState(),2);
                p.teleportTo(.5,221,.5);
                p.level().setBlock(POS,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
                p.getInventory().clearContent();
                p.getInventory().setItem(9,new ItemStack(Minerals.CINNABAR));
                p.getInventory().setItem(10,new ItemStack(Minerals.SPHALERITE));
                p.getInventory().setItem(11,new ItemStack(Items.GLASS_BOTTLE));
                p.openMenu((FacilityBlockEntity)p.level().getBlockEntity(POS));
            });
            c.waitFor(mc -> mc.gui.screen() instanceof FacilityScreen screen && InventoryRecipeBook.get(screen).hasCatalog());
            String mercury = c.computeOnClient(mc -> new ItemStack(Minerals.MERCURY_BOTTLE).getHoverName().getString());
            String zinc = c.computeOnClient(mc -> new ItemStack(Minerals.ZINC_NUGGET).getHoverName().getString());
            search(c, mercury);
            expectCard(c, mercury, true);
            c.clickScreenButton(mercury);
            c.waitTicks(5);
            c.takeScreenshot("metal-book-missing-retort");
            filter(c,true);
            expectCard(c,mercury,false);
            search(c,zinc);
            expectCard(c,zinc,false);
            world.getServer().runOnServer(s -> world.getConnection().getServerPlayer().level()
                .setBlock(POS.above(),Distiller.BLOCK.defaultBlockState(),3));
            expectCard(c,zinc,true);
            search(c,mercury);
            expectCard(c,mercury,false);
            filter(c,false);
            c.clickScreenButton(mercury);
            c.waitTicks(5);
            c.takeScreenshot("metal-book-missing-bottle");
            filter(c,true);
            expectCard(c,mercury,false);
            world.getServer().runOnServer(s -> {
                var retort = (DistillerBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(POS.above());
                retort.setItem(DistillerBlockEntity.BOTTLE,new ItemStack(Items.GLASS_BOTTLE));
            });
            expectCard(c,mercury,true);
            c.takeScreenshot("metal-book-ready");
            world.getServer().runOnServer(s -> {
                var retort = (DistillerBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(POS.above());
                retort.setItem(DistillerBlockEntity.OUTPUT,new ItemStack(Minerals.ZINC_NUGGET,64));
            });
            expectCard(c,mercury,false);
            filter(c,false);
            c.clickScreenButton(mercury);
            c.waitTicks(5);
            c.takeScreenshot("metal-book-blocked-output");
            filter(c,true);
            search(c,zinc);
            expectCard(c,zinc,false);
            world.getServer().runOnServer(s -> {
                var retort = (DistillerBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(POS.above());
                retort.setItem(DistillerBlockEntity.OUTPUT,ItemStack.EMPTY);
            });
            expectCard(c,zinc,true);
            search(c,mercury);
            expectCard(c,mercury,true);
            c.clickScreenButton(mercury);
            c.waitFor(mc -> mc.player.containerMenu.getSlot(4).getItem().is(Minerals.CINNABAR));
            world.getServer().runOnServer(s -> {
                var p = world.getConnection().getServerPlayer();
                var be = (FacilityBlockEntity)p.level().getBlockEntity(POS);
                if (!be.selected.equals(MERCURY) || be.batch!=1 || be.plan().crafted()!=1
                    || be.distiller().getItem(0).getCount()!=1 || p.getInventory().countItem(Items.GLASS_BOTTLE)!=1)
                    throw new AssertionError("A ready recipe must prepare exactly one batch");
                p.level().removeBlock(POS.above(),false);
            });
            expectCard(c,mercury,false);
            search(c,zinc);
            expectCard(c,zinc,false);
            System.out.println("DISTILLATION_BOOK live filtering, selection, output and removal passed");
        }
    }
}
