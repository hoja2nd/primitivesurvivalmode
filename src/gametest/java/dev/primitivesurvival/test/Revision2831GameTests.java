package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.resources.Identifier;
import net.minecraft.advancements.*;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;

public final class Revision2831GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    @GameTest public void partialPreselectedForgeFillsOneBatchBeforeIncreasing(GameTestHelper h){
        var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,1,1));world.setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)world.getBlockEntity(at);
        var p=Molar2812GameTests.player(h);p.getInventory().clearContent();p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(at));p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));p.getInventory().setItem(9,new ItemStack(Items.IRON_INGOT));
        be.setItem(2,new ItemStack(Items.IRON_INGOT));be.setItem(4,new ItemStack(Items.IRON_INGOT));be.selected="primitive_survival:weapons/iron_longsword";be.batch=1;
        var menu=new FacilityMenu(1,p.getInventory(),be);p.containerMenu=menu;check(h,FacilityCrafting.select(p,menu,be.selected).isEmpty(),"One missing ingot can complete the preset instead of requesting six ingots");check(h,be.batch==1&&be.getItem(6).is(Items.IRON_INGOT)&&be.getItem(6).getCount()==1&&p.getInventory().countItem(Items.IRON_INGOT)==0,"Exactly one complete batch is assembled");
        FacilityCrafting.select(p,menu,be.selected);check(h,be.batch==1,"Repeated click with insufficient extra materials preserves the prepared batch");p.getInventory().setItem(9,new ItemStack(Items.IRON_INGOT,3));FacilityCrafting.select(p,menu,be.selected);check(h,be.batch==2&&be.getItem(2).getCount()==2&&be.getItem(4).getCount()==2&&be.getItem(6).getCount()==2,"A complete batch can still grow normally");h.succeed();
    }
    @GameTest public void vanillaAwardsAreDisabledButExistingProgressIsNotDeleted(GameTestHelper h){
        var p=Molar2812GameTests.player(h);var holder=h.getLevel().getServer().getAdvancements().get(Identifier.parse("minecraft:story/mine_stone"));check(h,holder!=null,"Vanilla definitions remain available for save compatibility");var criterion=holder.value().criteria().keySet().iterator().next();check(h,!p.getAdvancements().award(holder,criterion),"New vanilla awards and reward side effects are disabled in an ordinary world");var old=p.getAdvancements().getOrStartProgress(holder);old.grantProgress(criterion);p.getAdvancements().award(holder,criterion);check(h,old.isDone(),"Previously loaded progress is retained");h.succeed();
    }
    @GameTest public void packetsHideOnlyVanillaWithoutMutatingSavedProgress(GameTestHelper h){
        var nativeHolder=h.getLevel().getServer().getAdvancements().get(Identifier.parse("minecraft:story/mine_stone"));var custom=new AdvancementHolder(Identifier.parse("primitive_survival:test_preserved"),nativeHolder.value());var progress=new AdvancementProgress();progress.update(nativeHolder.value().requirements());var originals=new HashMap<Identifier,AdvancementProgress>();originals.put(nativeHolder.id(),progress);originals.put(custom.id(),progress);
        var packet=new ClientboundUpdateAdvancementsPacket(true,List.of(new ClientboundUpdateAdvancementsPacket.PositionedAdvancement(nativeHolder,0,0),new ClientboundUpdateAdvancementsPacket.PositionedAdvancement(custom,0,0)),Set.of(),originals,true);
        check(h,packet.added().size()==1&&packet.added().getFirst().advancement().id().equals(custom.id())&&packet.progress().size()==1&&packet.progress().containsKey(custom.id()),"Only non-vanilla advancements reach the client");check(h,originals.size()==2&&originals.containsKey(nativeHolder.id()),"Filtering a packet never edits stored history");h.succeed();
    }
}
