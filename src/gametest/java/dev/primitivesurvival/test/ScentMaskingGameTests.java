package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.entities.*;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.*;

public final class ScentMaskingGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){return player(h,GameType.SURVIVAL);}
    private static ServerPlayer player(GameTestHelper h,GameType mode){var p=(ServerPlayer)h.makeMockServerPlayer(mode);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    @GameTest public void bothCarbonSourcesCraftInEveryOrderedPairAndConserveBatch(GameTestHelper h){
        String id="primitive_survival:scent_masking";var row=RecipeCatalog.all().get(id);var recipe=RecipeCatalog.resolve(id,row,true);
        for(var carbon:new Item[]{Items.COAL,Items.CHARCOAL})for(int a=0;a<9;a++)for(int b=0;b<9;b++)if(a!=b){
            var p=player(h);var grid=p.inventoryMenu.getCraftSlots();
            grid.setItem(a,new ItemStack(Items.CLAY_BALL,3));grid.setItem(b,new ItemStack(carbon,2));
            check(h,RecipeLayout.forGrid(row,recipe,grid)!=null,"Every ordered grid pair accepts clay and either carbon source");
            HandCrafting.refresh(p);check(h,HandCrafting.selected(p).equals(id),"Manual inference picks paste without a book choice");
            check(h,HandCrafting.craft(p,id,64,Map.of()).equals("crafted:2"),"Server batches only two available pairs");
            check(h,grid.getItem(a).getCount()==1&&grid.getItem(b).isEmpty(),"Three clay and two carbon leave one clay");
            check(h,p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.SCENT_MASKING)).mapToInt(ItemStack::getCount).sum()==4,"Each pair returns exactly two paste");
        }h.succeed();
    }
    @GameTest public void useConsumesOneInEitherHandRefreshesAndShowsNativeIcon(GameTestHelper h){
        var p=player(h);
        for(var hand:InteractionHand.values()){
            p.setItemInHand(hand,new ItemStack(ModItems.SCENT_MASKING,2));long before=System.currentTimeMillis();ModItems.SCENT_MASKING.use(h.getLevel(),p,hand);
            check(h,p.getItemInHand(hand).getCount()==1,"Server consumes one paste in either hand");
            check(h,p.getAttached(ScentMasking.DEADLINE)>=before+600_000&&ScentMasking.active(p),"Ten real minutes from application");
            var effect=p.getEffect(ScentMasking.EFFECT);check(h,effect.showIcon()&&!effect.isVisible()&&effect.getDuration()==12000,"Native status icon/duration without particle spam");
            p.setAttached(ScentMasking.DEADLINE,System.currentTimeMillis()+300_000);ModItems.SCENT_MASKING.use(h.getLevel(),p,hand);
            check(h,p.getItemInHand(hand).isEmpty()&&ScentMasking.remaining(p,System.currentTimeMillis())>599_000&&p.getEffect(ScentMasking.EFFECT).getAmplifier()==0,"Reuse resets ten minutes without stacking strength");
        }
        p=player(h,GameType.CREATIVE);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SCENT_MASKING));ModItems.SCENT_MASKING.use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        check(h,p.getMainHandItem().getCount()==1,"Native creative consumption rule survives");h.succeed();
    }
    @GameTest public void wallClockSurvivesSaveAndAcceleratedTicksExpiresAndMilkClears(GameTestHelper h){
        var p=player(h);ScentMasking.apply(p);long deadline=p.getAttached(ScentMasking.DEADLINE);
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());p.saveWithoutId(out);
        var copy=player(h);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
        check(h,copy.getAttached(ScentMasking.DEADLINE)==deadline&&ScentMasking.active(copy),"Player NBT restores same absolute deadline and native effect");
        for(int i=0;i<13000;i++)check(h,copy.getEffect(ScentMasking.EFFECT).tickServer(h.getLevel(),copy,()->{}),"Fast native ticks cannot spend wall-clock lifetime");
        check(h,copy.getAttached(ScentMasking.DEADLINE)==deadline&&ScentMasking.active(copy),"Accelerating ticks never extends or prematurely spends the ten-minute deadline");
        copy.removeAllEffects();ScentMasking.tick(copy,System.currentTimeMillis());check(h,!copy.hasAttached(ScentMasking.DEADLINE)&&!ScentMasking.active(copy),"Milk/native clear removes paste status too");
        ScentMasking.apply(copy);copy.setAttached(ScentMasking.DEADLINE,System.currentTimeMillis()-1);ScentMasking.tick(copy,System.currentTimeMillis());
        check(h,!copy.hasEffect(ScentMasking.EFFECT)&&!copy.hasAttached(ScentMasking.DEADLINE),"Expired wall-clock deadline clears status and icon");h.succeed();
    }
    @GameTest public void nativeTargetingCoversUnprofiledAnimalsAndPreyCrouchOnly(GameTestHelper h){
        var p=player(h);p.setPos(0,100,10);ScentMasking.apply(p);
        var condition=TargetingConditions.forNonCombat().range(16).ignoreLineOfSight();
        var fox=EntityTypes.FOX.create(h.getLevel(),EntitySpawnReason.COMMAND);fox.setPos(0,100,0);
        check(h,condition.test(h.getLevel(),fox,p),"Standing coated player retains native shy-animal range");
        p.setShiftKeyDown(true);check(h,!condition.test(h.getLevel(),fox,p),"Crouching halves native fox detection");p.setPos(0,100,5);
        check(h,condition.test(h.getLevel(),fox,p),"Nearby crouching player remains detectable");
        p.setShiftKeyDown(false);p.setPos(0,100,10);var llama=EntityTypes.LLAMA.create(h.getLevel(),EntitySpawnReason.COMMAND);llama.setPos(0,100,0);
        check(h,!condition.test(h.getLevel(),llama,p),"Unprofiled native non-fleeing animal range halves while standing");
        var dolphin=EntityTypes.DOLPHIN.create(h.getLevel(),EntitySpawnReason.COMMAND);dolphin.setPos(0,100,0);check(h,!condition.test(h.getLevel(),dolphin,p),"Native aquatic animals share the same reduced perception");
        var zombie=EntityTypes.ZOMBIE.create(h.getLevel(),EntitySpawnReason.COMMAND);zombie.setPos(0,100,0);check(h,condition.test(h.getLevel(),zombie,p),"Monsters retain original targeting");
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(0,100,10);check(h,condition.test(h.getLevel(),llama,cow),"Animal-to-animal perception is unchanged");
        p.removeAllEffects();check(h,condition.test(h.getLevel(),llama,p),"Removing status restores native range immediately");h.succeed();
    }
}
