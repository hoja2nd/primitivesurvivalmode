package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class Convenience276GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    @GameTest public void sevenNativeHerbsEachFeedOnePointAndApplyEveryHerbEffectForExactlyFiveSeconds(GameTestHelper h){
        var p=player(h);int herbs=0,effects=0;
        for(var entry:BrewingData.data().getAsJsonObject("herbs").entrySet()){
            p.removeAllEffects();p.getFoodData().setFoodLevel(10);var item=BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.getValue().getAsJsonObject().get("item").getAsString()));var stack=new ItemStack(item,2);
            check(h,stack.get(DataComponents.FOOD).nutrition()==1&&stack.get(DataComponents.FOOD).canAlwaysEat(),"Medicinal herbs feed half an icon and remain usable at full hunger");
            var result=stack.finishUsingItem(h.getLevel(),p);check(h,result.getCount()==1&&p.getFoodData().getFoodLevel()==11,"Native food completion consumes exactly one herb and restores one hunger point");
            var expected=BrewingData.dose(List.of(entry.getKey()));check(h,p.getActiveEffects().size()==expected.effects().size(),"Raw herbs do not add unrelated potion effects");
            for(var effect:expected.effects()){var applied=p.getEffect(BrewingEffects.effect(effect.id()));check(h,applied!=null&&applied.getDuration()==100&&applied.getAmplifier()==effect.amplifier(),"Each native herb effect uses the existing strength and exactly100 ticks");effects++;}herbs++;
        }
        check(h,herbs==7&&effects==9,"All seven herbs, including coca's three effects, were consumed");h.succeed();
    }
    @GameTest public void freshKelpFeedsOnePointWhileKeepingItsOriginalPlacementAndDriedKelp(GameTestHelper h){
        var p=player(h);p.getFoodData().setFoodLevel(10);var kelp=new ItemStack(Items.KELP,2);var dried=new ItemStack(Items.DRIED_KELP);var old=dried.get(DataComponents.FOOD);
        check(h,kelp.getItem() instanceof BlockItem&&!kelp.get(DataComponents.FOOD).canAlwaysEat(),"Kelp stays the original native plant item and eats only when hungry");kelp.finishUsingItem(h.getLevel(),p);check(h,kelp.getCount()==1&&p.getFoodData().getFoodLevel()==11&&p.getActiveEffects().isEmpty(),"Fresh kelp feeds half a hunger icon without medicinal effects");check(h,old.equals(dried.get(DataComponents.FOOD)),"Dried kelp keeps its original food components");h.succeed();
    }
    @GameTest public void rawHerbsDoNotShortenAnExistingLongerPotion(GameTestHelper h){
        var p=player(h);p.addEffect(new net.minecraft.world.effect.MobEffectInstance(BrewingEffects.SPEED,1200,2));var tea=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("primitive_survival:tea_leaves")));tea.finishUsingItem(h.getLevel(),p);check(h,p.getEffect(BrewingEffects.SPEED).getDuration()==1200,"Native effect merging preserves the longer medicine");h.succeed();
    }
    @GameTest public void normalAndBarbarianDeathsKeepTheirActualNamedWornWeaponsAndClearThemWhenLooted(GameTestHelper h){
        for(String type:List.of("tribesman","neanderthal"))for(Item item:List.of(Items.IRON_SWORD,Items.BOW,Items.AIR)){
            var n=Tribes.TYPES.get(type).create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),type.equals("neanderthal")?"neanderthal":"woodland",h.absolutePos(new BlockPos(2,100,2)),type.equals("neanderthal"));n.setPos(h.absoluteVec(new Vec3(2,100,2)));n.setNoAi(true);h.getLevel().addFreshEntity(n);
            var held=item==Items.AIR?ItemStack.EMPTY:new ItemStack(item);if(!held.isEmpty()){held.set(DataComponents.CUSTOM_NAME,Component.literal("Last actual weapon"));held.setDamageValue(7);}n.setItemSlot(EquipmentSlot.MAINHAND,held.copy());n.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));n.hurtServer(h.getLevel(),n.damageSources().genericKill(),1000);
            var bodies=h.getLevel().getEntitiesOfClass(CarcassEntity.class,n.getBoundingBox().inflate(4),c->n.getUUID().equals(c.source()));check(h,bodies.size()==1,"One actual death creates one tribe/barbarian corpse");var body=bodies.getFirst();check(h,ItemStack.matches(body.getItem(0),held)&&body.getItem(3).is(Items.SHIELD),"The actual pre-death main/offhand components survive without a default stone knife");
            var visual=(TribeNpc)body.clientVisual();check(h,ItemStack.matches(visual.getMainHandItem(),held)&&visual.getOffhandItem().is(Items.SHIELD),"Synchronized visual hands match actual loot, including an empty original hand");body.removeItemNoUpdate(0);body.removeItem(3,1);visual=(TribeNpc)body.clientVisual();check(h,visual.getMainHandItem().isEmpty()&&visual.getOffhandItem().isEmpty(),"Both visual hands clear when their actual slots are looted");
            var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());body.saveWithoutId(out);var copy=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));check(h,((TribeNpc)copy.clientVisual()).getMainHandItem().isEmpty()&&copy.getItem(0).isEmpty(),"A native save/load never restores looted weapons");body.discard();n.discard();
        }h.succeed();
    }
    @GameTest(maxTicks=80) public void airborneCampEvacuationHasANativeFlightPathWhereGroundSamplingAlwaysFails(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,130,2));var id=UUID.randomUUID();CampLedger.get(h.getLevel()).ensure(id,h.getLevel(),at,"woodland");CampLedger.get(h.getLevel()).sites(id,new CampSites(4,22,5,Map.of(),Map.of(),CampSites.Raid.EMPTY));
        var bee=EntityTypes.BEE.create(h.getLevel(),EntitySpawnReason.COMMAND);bee.setPos(Vec3.atCenterOf(at));bee.setNoGravity(true);bee.setNoAi(true);h.getLevel().addFreshEntity(bee);var start=bee.position();var exit=start.add(80,0,0);
        for(int i=0;i<30;i++)for(int vertical:new int[]{0,4,7})check(h,DefaultRandomPos.getPosTowards(bee,16,vertical,exit,Math.PI/3)==null,"The old ground sampler cannot find a stable floor in open high air");
        var guard=new CampTerritories.Guard(bee);check(h,guard.update(AnimalAIConfig.get("minecraft:bee"),h.getLevel().getGameTime()),"The native flying bee really overlaps this camp's habitat");for(int i=0;i<20&&bee.getNavigation().isDone();i++)guard.move(h.getLevel().getGameTime()+i*10);check(h,!bee.getNavigation().isDone(),"The aerial sampler creates a real native flight path without inventing a floor");bee.setNoAi(false);
        h.runAfterDelay(50,()->{check(h,bee.position().distanceToSqr(start)>9,"Actual native bee physics advances along the escape flight instead of hovering");CampLedger.get(h.getLevel()).destroy(id);bee.discard();h.succeed();});
    }
    @GameTest public void torchFadesForFortySecondsThenImmediatelyStopsIgnitionAndBecomesKindling(GameTestHelper h){
        long end=dev.primitivesurvival.fire.LightingClock.now()-20000;var s=new ItemStack(Torches.ITEM);s.set(ModComponents.TORCH_DEADLINE,end);
        for(long age:new long[]{-1,0,1,9999,10000,20000,30000,39999}){check(h,Torches.tick(s,end+age)==s&&Torches.ignition(s,end+age),"Normal and fading fire retain the same usable item until the last millisecond");float expected=(float)Math.clamp(1-age/40000.0,0,1);check(h,Math.abs(Torches.flame(end,end+age)-expected)<1e-6,"The native renderer receives a continuous forty-second decrease");check(h,s.getDamageValue()<23999&&s.get(ModComponents.TORCH_DEADLINE)==end,"The old burnt icon and fuel reset never appear");}
        check(h,Campfires.ignition(s)&&ToolFunctions.of(s).contains("ignition"),"A halfway faded torch still powers both block ignition and hand recipes");
        for(long age:new long[]{40000,40001,69999,70000})check(h,Torches.tick(s,end+age).is(ModItems.KINDLING)&&!Torches.ignition(s,end+age)&&Torches.light(end,end+age)==0&&Torches.flame(end,end+age)==0,"The endpoint and all former ember ages are extinguished without an extra phase");h.succeed();
    }
    @GameTest public void rememberedNativeBeeNestsAndFlowersAreNotBlockedByCampEvacuation(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,130,2));var id=UUID.randomUUID();CampLedger.get(h.getLevel()).ensure(id,h.getLevel(),at,"woodland");CampLedger.get(h.getLevel()).sites(id,new CampSites(4,22,5,Map.of(),Map.of(),CampSites.Raid.EMPTY));var bee=EntityTypes.BEE.create(h.getLevel(),EntitySpawnReason.COMMAND);bee.setPos(Vec3.atCenterOf(at));var guard=new CampTerritories.Guard(bee);var profile=AnimalAIConfig.get("minecraft:bee");check(h,guard.update(profile,0),"A homeless wild bee can still leave a camp overlap");bee.setHivePos(at.east(4));check(h,!guard.update(profile,20)&&!guard.leaving()&&bee.getHivePos().equals(at.east(4)),"Native hive memory releases camp evacuation without clearing the hive");bee.setHivePos(null);bee.setSavedFlowerPos(at.west(4));check(h,!guard.update(profile,40)&&bee.hasSavedFlowerPos(),"Native flower memory keeps normal pollination free to resume");CampLedger.get(h.getLevel()).destroy(id);h.succeed();
    }
    @GameTest public void placedStandingAndWallTorchesFadeThenExtinguishAndRecoverTheSameDeadline(GameTestHelper h){
        for(boolean wall:List.of(false,true)){
            var at=h.absolutePos(new BlockPos(wall?4:2,100,2));h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);for(var d:Direction.Plane.HORIZONTAL)h.getLevel().setBlock(at.relative(d),Blocks.STONE.defaultBlockState(),2);
            h.getLevel().setBlock(at,(wall?Torches.WALL:Torches.STANDING).defaultBlockState(),2);var be=(Torches.TorchEntity)h.getLevel().getBlockEntity(at);be.deadline=dev.primitivesurvival.fire.LightingClock.now()-20000;Torches.TorchEntity.tick(h.getLevel(),at,be.getBlockState(),be);
            check(h,be.getBlockState().getValue(Torches.STAGE)==6&&be.getBlockState().getLightEmission()==7,"Both native mounted variants reach half brightness halfway through forty seconds");var drops=net.minecraft.world.level.block.Block.getDrops(be.getBlockState(),h.getLevel(),at,be);check(h,drops.size()==1&&drops.getFirst().get(ModComponents.TORCH_DEADLINE)==be.deadline,"Breaking a fading torch preserves its actual original deadline");be.deadline=dev.primitivesurvival.fire.LightingClock.now()-40001;Torches.TorchEntity.tick(h.getLevel(),at,be.getBlockState(),be);check(h,h.getLevel().isEmptyBlock(at),"The forty-second endpoint immediately removes the mounted body and drops kindling");
        }h.succeed();
    }
}
