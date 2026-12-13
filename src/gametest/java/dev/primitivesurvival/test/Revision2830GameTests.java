package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.tutorial.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class Revision2830GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    @GameTest public void naturalResourcesMatchTheExactRawBudget(GameTestHelper h){
        var first=TutorialNature.FIRST;check(h,first.stream().filter(r->r.item()==ModItems.CHERT_PEBBLE).mapToInt(TutorialNature.Resource::count).sum()==1,"One chert makes the two required flakes");
        check(h,first.stream().filter(r->r.item()==ModItems.BASALT_PEBBLE).mapToInt(TutorialNature.Resource::count).sum()==1,"One basalt serves knapping before becoming the hammer head");
        check(h,first.stream().filter(r->r.item()==ModItems.BRANCH).mapToInt(TutorialNature.Resource::count).sum()==3,"Knife, axe and hammer need three handles");
        check(h,first.stream().filter(r->r.item()==ModItems.PLANT_FIBER).mapToInt(TutorialNature.Resource::count).sum()==9,"Three ropes need exactly nine fibers");
        check(h,TutorialNature.SECOND.stream().filter(r->r.item()==ModItems.PLANT_FIBER).mapToInt(TutorialNature.Resource::count).sum()==7,"Two ropes and one ember need seven fibers");h.succeed();
    }
    @GameTest public void toolAndFireRecipesUnlockOnlyInOrder(GameTestHelper h){
        check(h,TutorialNature.recipeVisible(0,0,"primitive_survival:rope")&&TutorialNature.recipeVisible(0,0,"primitive_survival:chert_flakes")&&!TutorialNature.recipeVisible(0,0,"primitive_survival:stone_knife"),"Only rope and flakes initially");
        check(h,TutorialNature.recipeVisible(0,3,"primitive_survival:stone_knife")&&!TutorialNature.recipeVisible(0,3,"primitive_survival:stone_axe"),"Both basics unlock knife only");
        check(h,TutorialNature.recipeVisible(0,7,"primitive_survival:stone_axe")&&!TutorialNature.recipeVisible(0,7,"primitive_survival:stone_hammer"),"Knife unlocks axe before hammer");
        check(h,TutorialNature.recipeVisible(0,15,"primitive_survival:stone_hammer"),"Axe unlocks hammer");
        check(h,TutorialNature.recipeVisible(1,0,"primitive_survival:unlit_torch")&&!TutorialNature.recipeVisible(1,0,"primitive_survival:bow_drill")&&!TutorialNature.recipeVisible(1,32,"primitive_survival:torch")&&TutorialNature.recipeVisible(1,96,"primitive_survival:light_torch_ember"),"Unlit torch, drill and lit torch unlock in order");h.succeed();
    }
    @GameTest public void newProgressRoundTripsAndOldProgressStillLoads(GameTestHelper h){
        var progress=new TutorialRooms.Progress();progress.craft("primitive_survival:rope");progress.craft("primitive_survival:chert_flakes");progress.finish(5);
        var saved=TutorialRooms.Progress.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,progress).getOrThrow();var loaded=TutorialRooms.Progress.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,saved).getOrThrow();
        check(h,loaded.learned()==3&&loaded.completed(5),"Actual recipe achievements and completion persist");
        var old=com.google.gson.JsonParser.parseString("{\"completed\":5,\"entered\":[\"old-player\"]}");var legacy=TutorialRooms.Progress.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,old).getOrThrow();check(h,legacy.completed(0)&&legacy.completed(2)&&legacy.learned()==0&&!legacy.enter("old-player"),"Schema 2's existing progress remains readable");h.succeed();
    }
    @GameTest public void keyIdentityAndOrdinaryWorldRulesStaySeparate(GameTestHelper h){
        check(h,TutorialFinale.key(TutorialFinale.key())&&!TutorialFinale.key(new net.minecraft.world.item.ItemStack(Items.TRIPWIRE_HOOK)),"A generic tripwire hook cannot unlock the exit");
        var player=Molar2812GameTests.player(h);check(h,!TutorialRooms.modern(player.level())&&TutorialRooms.recipeVisible(player,"primitive_survival:stone_axe"),"Unmarked worlds keep their catalog");player.setHealth(.5F);check(h,player.getHealth()==.5F,"Ordinary worlds have no tutorial health floor");h.succeed();
    }
}
