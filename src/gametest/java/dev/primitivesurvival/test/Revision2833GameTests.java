package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.world.*;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;

public final class Revision2833GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static int resin(GameTestHelper h,BlockPos at){return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(3),e->e.getItem().is(ModItems.RESIN)).stream().mapToInt(e->e.getItem().getCount()).sum();}
    @GameTest public void oneAxeClickHarvestsResinWithoutStrippingOrWear(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,2,2));var p=Molar2812GameTests.player(h);p.setGameMode(GameType.SURVIVAL);p.setPos(Vec3.atCenterOf(at).add(0,0,2));var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.SOUTH,at,false);
        for(var axe:List.of(Items.IRON_AXE,ModItems.STONE_AXE,ModItems.OBSIDIAN_AXE))for(var hand:InteractionHand.values()){
            p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var tool=new ItemStack(axe);tool.setDamageValue(7);p.setItemInHand(hand,tool);w.setBlock(at,Pines.LOG.defaultBlockState().setValue(Pines.PineLog.RESIN_LEVEL,3),3);int before=resin(h,at);int used=p.getStats().getValue(net.minecraft.stats.Stats.ITEM_USED.get(axe));
            var result=UseBlockCallback.EVENT.invoker().interact(p,w,hand,hit);
            check(h,result.consumesAction()&&w.getBlockState(at).is(Pines.LOG)&&w.getBlockState(at).getValue(Pines.PineLog.RESIN_LEVEL)==0,"Harvest consumes the complete interaction and leaves the pine bark intact: "+axe+" "+hand);
            check(h,tool.getDamageValue()==7&&resin(h,at)==before+1&&p.getStats().getValue(net.minecraft.stats.Stats.ITEM_USED.get(axe))==used,"Harvest drops exactly one resin with no stripping wear/stat");
            check(h,UseBlockCallback.EVENT.invoker().interact(p,w,hand,hit).consumesAction()&&w.getBlockState(at).is(WoodStripping.STRIPPED.get(Pines.LOG))&&tool.getDamageValue()==8,"A later intentional click still strips with one wear");
            check(h,resin(h,at)==before+1,"Stripping does not duplicate the harvested resin");
        }h.succeed();
    }
    @GameTest public void incompleteResinStillUsesTheExistingSingleClickStripping(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,2,2));var p=Molar2812GameTests.player(h);p.setGameMode(GameType.SURVIVAL);p.setPos(Vec3.atCenterOf(at).add(0,0,2));var hit=new BlockHitResult(Vec3.atCenterOf(at),Direction.SOUTH,at,false);
        for(int level=0;level<3;level++){
            var axe=new ItemStack(Items.IRON_AXE);p.setItemInHand(InteractionHand.MAIN_HAND,axe);w.setBlock(at,Pines.LOG.defaultBlockState().setValue(Pines.PineLog.RESIN_LEVEL,level),3);int before=resin(h,at);
            check(h,UseBlockCallback.EVENT.invoker().interact(p,w,InteractionHand.MAIN_HAND,hit).consumesAction()&&w.getBlockState(at).is(WoodStripping.STRIPPED.get(Pines.LOG))&&axe.getDamageValue()==1&&resin(h,at)==before,"Stages0..2 keep normal stripping without invented resin");
        }h.succeed();
    }
}
