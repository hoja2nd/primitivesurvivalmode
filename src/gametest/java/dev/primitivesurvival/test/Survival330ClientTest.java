package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tobacco.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import static dev.primitivesurvival.metallurgy.FacilityBlockEntity.*;

public final class Survival330ClientTest implements FabricClientGameTest {
    private static final BlockPos POS=new BlockPos(0,221,3);
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void click(ClientGameTestContext c,int slot,ContainerInput action){
        c.runOnClient(mc->{
            if(slot==0 && mc.gui.screen() instanceof InventoryScreen screen){
                var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+172,bounds.primitive$getTop()+42,new net.minecraft.client.input.MouseButtonInfo(1,1));
                screen.mouseClicked(event,false);
                screen.mouseReleased(event);
            }else mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,slot,0,action,mc.player);
        });
        c.waitTicks(4);
    }
    private static void select(ClientGameTestContext c,String recipe){
        c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:"+recipe));
        c.waitTicks(6);
    }
    @Override public void runTest(ClientGameTestContext c){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        int[] paused=new int[2];
        try(var w=c.worldBuilder().adjustSettings(ui->{
            ui.setName("Survival crafting");ui.setSeed("42");ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);
        }).create()){
            save=w.getWorldSave();
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                dev.primitivesurvival.appearance.PlayerAppearance.accept(p,dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT);
                for(var pos:BlockPos.betweenClosed(-3,220,-3,3,220,5))p.level().setBlock(pos,Blocks.STONE.defaultBlockState(),2);
                p.teleportTo(.5,221,.5);
                p.level().setBlock(POS,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
                p.getInventory().clearContent();
                p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));
                p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));
                p.getInventory().setItem(2,new ItemStack(RecipeCatalog.item("primitive_survival:tea_log")));
                p.getInventory().setItem(3,new ItemStack(Tobacco.LEAF));
                p.getInventory().setItem(4,new ItemStack(Tobacco.POWDER,1));
                p.getInventory().setItem(5,new ItemStack(Tobacco.DRIED,6));
                p.inventoryMenu.broadcastChanges();
            });
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
            select(c,"cigar");
            c.waitTicks(4);
            c.takeScreenshot("330-missing");
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                MaterialPouch.get(p).setItem(35,new ItemStack(Tobacco.POWDER,5));
            });
            c.waitTicks(4);
            c.takeScreenshot("330-supplied");
            select(c,"oak_planks");
            c.takeScreenshot("330-tea");
            w.getServer().runOnServer(s->{
                var menu=w.getConnection().getServerPlayer().inventoryMenu;
                System.out.println("SURVIVAL tea "+menu.getCraftSlots().getItem(4)+" -> "+menu.getResultSlot().getItem());
            });
            click(c,0,ContainerInput.QUICK_MOVE);
            w.getServer().runOnServer(s->check(w.getConnection().getServerPlayer().getInventory().countItem(dev.primitivesurvival.brewing.HerbTrees.TEA_PLANKS.asItem())==4,"Tea conversion"));
            select(c,"cigar");
            c.takeScreenshot("330-cigar");
            w.getServer().runOnServer(s->{
                var grid=w.getConnection().getServerPlayer().inventoryMenu.getCraftSlots();
                for(int i=0;i<9;i++)check(grid.getItem(i).is(i<3?Items.AIR:i<6?Tobacco.POWDER:Tobacco.DRIED),"Cigar slot "+i);
            });
            click(c,0,ContainerInput.QUICK_MOVE);
            c.waitTicks(12);
            w.getServer().runOnServer(s->System.out.println("SURVIVAL first "+w.getConnection().getServerPlayer().getInventory().getNonEquipmentItems().stream().filter(Cigars::is).map(Tobacco::fuel).toList()));
            select(c,"cigar");
            click(c,0,ContainerInput.QUICK_MOVE);
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                check(p.getInventory().getNonEquipmentItems().stream().anyMatch(stack->stack.is(Tobacco.CIGAR)&&stack.getCount()==2),"Two separate crafts merge");
                System.out.println("SURVIVAL cigars "+p.getInventory().getNonEquipmentItems().stream().filter(Cigars::is).map(x->x+" "+Tobacco.fuel(x)).toList());
                p.getInventory().setItem(9,new ItemStack(Items.COPPER_INGOT,5));
                p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Torches.ITEM));
                var be=(FacilityBlockEntity)p.level().getBlockEntity(POS);
                be.setItem(FUEL,new ItemStack(Items.CHARCOAL,3));
                be.setItem(BELLOWS,new ItemStack(ModItems.BELLOWS));
                be.setItem(4,new ItemStack(Items.IRON_INGOT));
                be.setItem(0,new ItemStack(ModItems.HEMATITE));
                p.inventoryMenu.broadcastChanges();
            });
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                p.getInventory().setItem(6,new ItemStack(Items.OAK_LOG,2));
                p.getInventory().setItem(7,new ItemStack(ModItems.METAL_NAIL,3));
                p.inventoryMenu.broadcastChanges();
            });
            select(c,"oak_door");
            c.takeScreenshot("330-door-short");
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                p.getInventory().getItem(7).grow(1);
                p.inventoryMenu.broadcastChanges();
            });
            c.waitTicks(4);
            select(c,"oak_door");
            c.takeScreenshot("330-door-layout");
            w.getServer().runOnServer(s->{
                var grid=w.getConnection().getServerPlayer().inventoryMenu.getCraftSlots();
                for(int i=0;i<9;i++){
                    var stack=grid.getItem(i);
                    if(i==1||i==4)check(stack.is(Items.OAK_LOG),"Door log "+i);
                    else if(i==2||i==5||i==8)check(stack.is(ModItems.METAL_NAIL)&&stack.getCount()==(i==2?2:1),"Door nail "+i);
                    else check(stack.isEmpty(),"Empty door slot "+i);
                }
            });
            click(c,0,ContainerInput.QUICK_MOVE);
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                check(p.getInventory().countItem(Items.OAK_DOOR)==1,"Door output");
                p.getInventory().setItem(0,new ItemStack(Items.STICK));
                p.inventoryMenu.broadcastChanges();
            });
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitFor(mc->mc.player.getOffhandItem().is(Torches.ITEM)&&mc.level.getBlockState(POS).is(Facilities.BLOCKS[Facilities.LARGE]));
            Revision2838ClientTest.aim(c,Vec3.atCenterOf(POS));
            c.getInput().pressMouse(3);
            c.waitTicks(2);
            c.runOnClient(mc->{
                System.out.println("SURVIVAL swing "+mc.player.getCurrentSwing());
                check(mc.player.getCurrentSwing()!=null&&mc.player.getCurrentSwing().hand()==InteractionHand.OFF_HAND,"Offhand swing");
            });
            c.waitTicks(7);
            c.getInput().pressMouse(3);
            c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);
            c.waitFor(mc->mc.player.containerMenu.getSlot(22).getItem().is(Items.COPPER_INGOT));
            click(c,22,ContainerInput.PICKUP);
            c.clickScreenButton(c.computeOnClient(mc->net.minecraft.network.chat.Component.translatable("primitive.pouch").getString()));
            c.waitTicks(4);
            c.takeScreenshot("330-pouch");
            c.runOnClient(mc->check(mc.player.containerMenu.getCarried().isEmpty()&&mc.player.containerMenu.getSlot(58).getItem().getCount()==5,"Synchronized deposit"));
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                check(MaterialPouch.get(p).getItem(0).getCount()==5&&p.containerMenu.getCarried().isEmpty(),"Single deposit");
                System.out.println("SURVIVAL pouch "+MaterialPouch.get(p).getItem(0)+" carried "+p.containerMenu.getCarried());
            });
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(5);
            for(int i=0;i<2;i++){
                int pass=i;
                w.getServer().runOnServer(s->{
                    var be=(FacilityBlockEntity)s.overworld().getBlockEntity(POS);
                    if(pass==0){paused[0]=be.cellProgress(0);paused[1]=be.cellProgress(4);}
                    else check(be.cellProgress(4)==paused[1]&&be.cellProgress(0)>paused[0],"Only heating advances while closed");
                    System.out.println("SURVIVAL closed "+be.cellProgress(0)+" "+be.cellProgress(4)+" "+be.getItem(OUTPUT));
                });
                c.waitTicks(25);
            }
        }
        try(var w=save.open()){
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                var be=(FacilityBlockEntity)s.overworld().getBlockEntity(POS);
                check(p.getInventory().countItem(Tobacco.CIGAR)==2&&MaterialPouch.get(p).countItem(Items.COPPER_INGOT)==5,"Saved inventory and pouch");
                check(be.cellProgress(4)==paused[1]&&be.getItem(4).is(Items.IRON_INGOT),"Saved paused forge");
                p.openMenu(be);
            });
            c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);
            c.waitFor(mc->mc.player.containerMenu.getSlot(OUTPUT).getItem().getCount()==2,180);
            c.takeScreenshot("330-plate-output");
            click(c,OUTPUT,ContainerInput.QUICK_MOVE);
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                var be=(FacilityBlockEntity)s.overworld().getBlockEntity(POS);
                check(p.getInventory().countItem(RecipeCatalog.item("primitive_survival:iron_plate"))==2&&p.getInventory().getItem(1).getDamageValue()==3,"One plate batch and one hammer wear after planks and door");
                check(be.getItem(outputSlot(0)).is(ModItems.IRON_PIECE),"Ordinary heating completed");
                System.out.println("SURVIVAL reload OK");
            });
            c.runOnClient(mc->mc.player.closeContainer());
            c.waitTicks(5);
            checkWood(c,w);
        }
        try(var w=save.open()){
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                for(String wood:java.util.List.of("tea","coca")){
                    check(p.getInventory().countItem(RecipeCatalog.item("primitive_survival:"+wood+"_planks"))==2,"Saved wood "+wood);
                    var at=POS.offset(wood.equals("tea")?-1:1,0,0);
                    check(s.overworld().getBlockState(at).is(dev.primitivesurvival.records.RecordShelves.BLOCKS.get(wood)),"Saved shelf "+wood);
                    check(s.overworld().getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity,"Saved shelf entity");
                }
                System.out.println("WOOD331_OK");
            });
        }
    }

    private static void checkWood(ClientGameTestContext c,TestSingleplayerContext w){
        w.getServer().runOnServer(s->{
            var p=w.getConnection().getServerPlayer();
            p.getInventory().clearContent();
            p.getInventory().setItem(0,new ItemStack(ModItems.STONE_AXE));
            p.getInventory().setItem(1,new ItemStack(ModItems.IRON_HAMMER));
            p.getInventory().setItem(2,new ItemStack(ModItems.METAL_NAIL,4));
            p.inventoryMenu.broadcastChanges();
        });
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
        for(String wood:java.util.List.of("tea","coca")){
            var planks=RecipeCatalog.item("primitive_survival:"+wood+"_planks");
            for(String prefix:java.util.List.of("","stripped_")){
                var log=RecipeCatalog.item("primitive_survival:"+prefix+wood+"_log");
                w.getServer().runOnServer(s->{
                    var p=w.getConnection().getServerPlayer();
                    p.getInventory().setItem(9,new ItemStack(log));
                    p.inventoryMenu.broadcastChanges();
                });
                c.waitFor(mc->mc.player.getInventory().getItem(9).is(log));
                select(c,"oak_planks");
                c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(planks),100);
                c.runOnClient(mc->check(!InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasGhostPreview(),
                    "An available wood must not retain the red dot for a different species"));
                c.takeScreenshot("331-"+prefix+wood);
                click(c,0,ContainerInput.QUICK_MOVE);
            }
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                check(p.getInventory().countItem(planks)==8&&p.getInventory().countItem(Items.OAK_PLANKS)==0,"Two matching batches");
            });
            select(c,"records/oak_record_shelf");
            var shelf=dev.primitivesurvival.records.RecordShelves.BLOCKS.get(wood);
            c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(shelf.asItem()),100);
            c.takeScreenshot("331-"+wood+"-shelf");
            click(c,0,ContainerInput.QUICK_MOVE);
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                check(p.getInventory().countItem(planks)==2,"Six planks spent");
                var at=POS.offset(wood.equals("tea")?-1:1,0,0);
                p.level().setBlockAndUpdate(at,shelf.defaultBlockState());
                for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(shelf.asItem()))p.getInventory().getItem(i).shrink(1);
            });
        }
        c.runOnClient(mc->mc.player.closeContainer());
        c.waitTicks(5);
        Revision2838ClientTest.aim(c,Vec3.atCenterOf(POS));
        c.takeScreenshot("331-shelves");
    }
}
