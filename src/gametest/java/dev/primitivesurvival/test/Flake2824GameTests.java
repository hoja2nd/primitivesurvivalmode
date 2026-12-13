package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;

public final class Flake2824GameTests {
    @GameTest public void allFourFlakesOpenAndHarvestFromEitherHandOrPouchWithExistingWearAndStaleMenuGuards(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2,3,2)));
        for(var item:List.of(ModItems.CHERT_FLAKE,ModItems.QUARTZITE_FLAKE,ModItems.HORNFELS_FLAKE,ModItems.OBSIDIAN_FLAKE))for(int place=0;place<3;place++){
            p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);MaterialPouch.get(p).clearContent();var tool=new ItemStack(item);if(place==2)MaterialPouch.get(p).setItem(0,tool);else p.setItemInHand(place==0?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND,tool);
            var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(p.position().add(0,0,1));var body=Carcasses.create(h.getLevel(),cow);body.interact(p,InteractionHand.MAIN_HAND,new net.minecraft.world.phys.Vec3(0,.2,0));h.assertTrue(p.containerMenu instanceof CarcassMenu,Component.literal("All tagged flakes open the actual carcass menu from hands or pouch"));var menu=(CarcassMenu)p.containerMenu;h.assertTrue(!menu.quickMoveStack(p,0).isEmpty()&&ToolWear.damage(tool)==1,Component.literal("Real harvesting consumes one existing flake durability"));
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);MaterialPouch.get(p).clearContent();h.assertTrue(!menu.stillValid(p)&&menu.quickMoveStack(p,2).isEmpty(),Component.literal("Removing the only flake rejects stale extraction packets"));p.closeContainer();body.discard();
        }
        var pair=new ItemStack(ModItems.CHERT_FLAKE,2);ToolWear.set(pair,ToolWear.maximum(pair)-1);p.setItemInHand(InteractionHand.MAIN_HAND,pair);Carcasses.wearKnife(p);h.assertTrue(pair.getCount()==1&&ToolWear.damage(pair)==0,Component.literal("Breaking one active flake exposes exactly one fresh remaining flake"));Carcasses.wearKnife(p);h.assertTrue(pair.getCount()==1&&ToolWear.damage(pair)==1,Component.literal("The next flake starts its own wear"));var broken=new ItemStack(ModItems.CHERT_FLAKE);ToolWear.set(broken,ToolWear.maximum(broken));p.setItemInHand(InteractionHand.MAIN_HAND,broken);h.assertTrue(Carcasses.knife(p).isEmpty(),Component.literal("A fully worn flake cannot open or harvest"));h.succeed();
    }
}
