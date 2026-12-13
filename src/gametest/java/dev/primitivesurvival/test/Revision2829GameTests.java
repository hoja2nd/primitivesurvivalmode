package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.tutorial.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class Revision2829GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void eachRoomAcceptsItsOwnResultAndNeverAnEmptyOrUnrelatedStack(GameTestHelper h){
        for(var lesson:TutorialLessons.ALL){var box=new SimpleContainer(27);check(h,!lesson.ready(box),"Empty submission cannot pass room "+lesson.index());box.setItem(0,new ItemStack(Items.DIRT,64));check(h,!lesson.ready(box),"Wrong results cannot pass");
            var goal=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(lesson.result())));
            if(lesson.state().equals("lit_torch"))Torches.start(goal);
            if(lesson.state().equals("lit_lamp"))goal=Lanterns.ignite(Lanterns.refill(goal,LightingClock.now()),LightingClock.now());
            box.setItem(26,goal);check(h,lesson.ready(box),"The last barrel slot is recognized in room "+lesson.index());
        }h.succeed();
    }
    @GameTest public void fireAndLightingRequireARealBurningResult(GameTestHelper h){
        var torch=new SimpleContainer(new ItemStack(ModItems.UNLIT_TORCH));check(h,!TutorialLessons.ALL.get(1).ready(torch),"Unlit torch is not a completed result");
        var lamp=new SimpleContainer(new ItemStack(Lanterns.STONE_ITEM));check(h,!TutorialLessons.ALL.get(6).ready(lamp),"Empty stone lamp cannot pass");lamp.setItem(0,Lanterns.refill(new ItemStack(Lanterns.STONE_ITEM),LightingClock.now()));check(h,!TutorialLessons.ALL.get(6).ready(lamp),"Fueled but unlit lamp cannot pass");h.succeed();
    }
    @GameTest public void recipesAreLimitedToTheRoomAndNormalWorldsKeepTheirCatalog(GameTestHelper h){
        check(h,TutorialLessons.recipeVisible(0,"primitive_survival:rope")&&TutorialLessons.recipeVisible(0,"primitive_survival:stone_axe"),"Tool lesson includes its intermediate rope and final axe");
        check(h,!TutorialLessons.recipeVisible(0,"primitive_survival:brewing/prepare_beer_pot")&&!TutorialLessons.recipeVisible(5,"primitive_survival:stone_axe"),"Other subjects stay hidden");
        check(h,TutorialLessons.recipeVisible(TutorialLessons.NORMAL,"primitive_survival:stone_axe"),"Normal worlds keep recipes");
        check(h,RecipeCatalog.all().keySet().stream().noneMatch(id->TutorialLessons.recipeVisible(7,id)),"Trading has no crafting recipes");
        var p=Molar2812GameTests.player(h);check(h,TutorialRooms.context(p)==TutorialLessons.NORMAL,"An unmarked server has no tutorial restrictions");h.succeed();
    }
    @GameTest public void completedRoomFlagsRoundTripWithoutPlayerOrRecipeData(GameTestHelper h){
        var state=new TutorialRooms.Progress();state.finish(0);state.finish(7);check(h,state.enter("first-player")&&!state.enter("first-player"),"First entry is recorded once");var saved=TutorialRooms.Progress.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,state).getOrThrow();var loaded=TutorialRooms.Progress.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,saved).getOrThrow();
        check(h,loaded.completed(0)&&loaded.completed(7)&&!loaded.completed(1)&&!loaded.enter("first-player")&&loaded.enter("second-player"),"Completion flags survive native SavedData codec");h.succeed();
    }
}
