package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import static dev.primitivesurvival.metallurgy.FacilityBlockEntity.*;

public final class Hearth328ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private BlockPos pos;
    private FacilityBlockEntity hearth(MinecraftServer s){return (FacilityBlockEntity)s.overworld().getBlockEntity(pos);}
    private static void quick(ClientGameTestContext c,int index){
        c.runOnClient(mc->mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId,index,0,ContainerInput.QUICK_MOVE,mc.player));
        c.waitTicks(3);
    }
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(5);}
    private void open(ClientGameTestContext c,TestSingleplayerContext w){
        w.getServer().runOnServer(s->w.getConnection().getServerPlayer().openMenu(hearth(s)));
        c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen screen&&screen.getMenu().large());
    }
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;
        try(var w=c.worldBuilder().adjustSettings(ui->{
            ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Hearth survival");
        }).create()){
            save=w.getWorldSave();
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                p.setGameMode(GameType.SURVIVAL);
                pos=p.blockPosition().offset(2,2,0);
                var stand=pos.offset(-2,0,0);
                for(int i=0;i<3;i++)s.overworld().setBlockAndUpdate(stand.above(i),Blocks.AIR.defaultBlockState());
                s.overworld().setBlockAndUpdate(stand.below(),Blocks.STONE.defaultBlockState());
                p.teleportTo(stand.getX()+.5,stand.getY(),stand.getZ()+.5);
                s.overworld().setBlockAndUpdate(pos,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
                var be=hearth(s);
                be.setItem(EMBER,new ItemStack(ModItems.EMBER));be.setItem(FUEL,new ItemStack(Items.CHARCOAL,8));
                for(int i=0;i<9;i++)be.setItem(i,new ItemStack(i==1?Items.CLAY_BALL:ModItems.HEMATITE,i==5?2:1));
                be.setItem(outputSlot(0),new ItemStack(ModItems.IRON_PIECE,64));
            });
            open(c,w);
            c.waitFor(mc->((FacilityScreen)mc.gui.screen()).getMenu().cellGauge(5)>2);
            c.takeScreenshot("328-parallel-heat");
            close(c);
            w.getServer().runOnServer(s->{
                var be=hearth(s);
                check(be.cellProgress(0)==0&&be.cellProgress(5)>0&&be.cellProgress(5)<200,"Independent active timers");
                System.out.println("HEARTH_SAVE ticks="+be.cellProgress(5));
            });
        }
        try(var w=save.open()){
            w.getConnection().waitForChunksRender();
            open(c,w);
            w.getServer().waitFor(s->hearth(s).getItem(outputSlot(5)).getCount()==2,550);
            c.waitTicks(5);
            c.runOnClient(mc->{
                var menu=(FacilityMenu)mc.player.containerMenu;
                for(int i=0;i<9;i++){
                    var slot=menu.getSlot(menu.resultIndex(i));
                    int n=i==0?64:i==5?2:1;
                    check(slot.getContainerSlot()==outputSlot(i)&&slot.x==107+i%3*18&&menu.getSlot(i).x==menu.getSlot(EMBER).x+i%3*18&&slot.x-menu.getSlot(i).x==81&&slot.y==18+i/3*18
                        &&slot.getItem().is(i==1?Items.BRICK:ModItems.IRON_PIECE)&&slot.getItem().getCount()==n,"Client output "+i);
                }
            });
            c.takeScreenshot("328-reopened-outputs");
            int blocked=c.computeOnClient(mc->((FacilityMenu)mc.player.containerMenu).resultIndex(0));
            quick(c,blocked);
            w.getServer().waitFor(s->hearth(s).getItem(outputSlot(0)).getCount()==1,260);
            for(int i=0;i<9;i++){
                int cell=i;
                quick(c,c.computeOnClient(mc->((FacilityMenu)mc.player.containerMenu).resultIndex(cell)));
            }
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();
                var be=hearth(s);
                check(p.getInventory().countItem(ModItems.IRON_PIECE)==73&&p.getInventory().countItem(Items.BRICK)==1,"All results recovered once");
                for(int i=0;i<9;i++)check(be.getItem(i).isEmpty()&&be.getItem(outputSlot(i)).isEmpty(),"Cleared "+i);
                p.getInventory().setItem(8,new ItemStack(ModItems.IRON_HAMMER));
                be.setItem(4,new ItemStack(Items.IRON_INGOT));
            });
            w.getServer().waitFor(s->hearth(s).cellProgress(4)>=70,120);
            w.getServer().runOnServer(s->{
                var be=hearth(s);
                be.setItem(3,new ItemStack(Items.IRON_INGOT));
                be.setItem(OUTPUT,new ItemStack(Items.BRICK,64));
            });
            c.waitTicks(205);
            w.getServer().runOnServer(s->{
                var be=hearth(s);
                check(be.selected.endsWith("iron_hammer_head")&&be.cellProgress(4)==0&&be.progress==0&&be.getItem(3).getCount()==1
                    &&be.getItem(4).getCount()==1&&be.getItem(outputSlot(3)).isEmpty(),"Reserved layout");
            });
            quick(c,OUTPUT);
            c.waitTicks(155);
            w.getServer().runOnServer(s->check(hearth(s).getItem(OUTPUT).isEmpty(),"No inherited heat"));
            w.getServer().waitFor(s->hearth(s).getItem(OUTPUT).is(ModItems.IRON_HAMMER_HEAD),100);
            quick(c,OUTPUT);
            w.getServer().runOnServer(s->{
                var p=w.getConnection().getServerPlayer();var be=hearth(s);
                check(p.getInventory().countItem(Items.BRICK)==65&&p.getInventory().countItem(ModItems.IRON_HAMMER_HEAD)==1
                    &&be.getItem(3).isEmpty()&&be.getItem(4).isEmpty()&&be.getItem(FUEL).getCount()==7,"One forge and one fuel");
                System.out.println("HEARTH_CLIENT_OK iron=73 bricks=65 hammerHead=1 sharedFuel=1");
            });
            close(c);
        }
    }
}
