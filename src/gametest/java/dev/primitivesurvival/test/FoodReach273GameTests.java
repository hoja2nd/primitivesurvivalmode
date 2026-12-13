package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.entities.Wildlife;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.phys.*;

public final class FoodReach273GameTests {
    @GameTest public void restingFlyingAndBurningBatsKeepExactlyOneMeatInSavedHarvestableBodies(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,3,2));p.getInventory().setItem(1,new ItemStack(ModItems.STONE_KNIFE));int harvests=0;
        for(boolean resting:List.of(false,true))for(boolean burning:List.of(false,true)){
            var bat=(net.minecraft.world.entity.ambient.Bat)mob(h,EntityTypes.BAT,at);bat.setResting(resting);if(burning)bat.setRemainingFireTicks(100);int before=drops(h,at,ModItems.GAME_MEAT);kill(h,bat);var found=bodies(h,bat);check(h,found.size()==1,"Resting/flying/burning bat death creates one persistent body");var b=found.getFirst();check(h,b.getItem(0).is(ModItems.GAME_MEAT)&&b.getItem(0).getCount()==1&&b.getItem(1).isEmpty()&&b.getItem(2).isEmpty()&&b.getItem(3).isEmpty()&&drops(h,at,ModItems.GAME_MEAT)==before,"Only one raw wild meat is stored; no added hides, bones or duplicate loose item");
            var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess());b.saveWithoutId(out);var loaded=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));check(h,loaded.species().equals("minecraft:bat")&&loaded.source().equals(bat.getUUID())&&loaded.expires==b.expires&&loaded.getItem(0).getCount()==1,"Native entity/item codecs preserve the bat, source, deadline and single meat");
            p.setPos(b.position());var menu=new CarcassMenu(2,p.getInventory(),b);p.containerMenu=menu;menu.clicked(0,0,net.minecraft.world.inventory.ContainerInput.PICKUP,p);harvests++;check(h,menu.getCarried().is(ModItems.GAME_MEAT)&&menu.getCarried().getCount()==1&&b.getItem(0).isEmpty()&&p.getInventory().getItem(1).getDamageValue()==harvests,"The native carcass slot harvests once and wears the knife once");menu.setCarried(ItemStack.EMPTY);p.containerMenu=p.inventoryMenu;b.discard();bat.discard();
        }h.succeed();
    }
    @GameTest public void ironAndMeteoricLongswordsDealTheirRequestedEightAndNineActualDamage(GameTestHelper h){
        var p=player(h);for(var sword:List.of(new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")),new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword")),dev.primitivesurvival.metallurgy.MeteoricFinish.finish(new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword"))))){
            var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setNoAi(true);target.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);target.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,3,2))));h.getLevel().addFreshEntity(target);p.setPos(target.position().add(0,0,-1));p.setItemInHand(InteractionHand.MAIN_HAND,sword);for(int i=0;i<30;i++)p.doTick();p.setOnGround(true);p.resetFallDistance();p.setSprinting(false);p.setSpeed(.1F);p.setDeltaMovement(Vec3.ZERO);p.attack(target);float expected=sword.is(MetalWeapons.ITEMS.get("iron_longsword"))?8:9;check(h,CombatRules.damage(sword)==expected&&Math.abs(target.getHealth()-(100-expected))<.001,"Iron has eight; raw and etched meteoric swords have nine tooltip and actual melee damage");target.discard();
        }h.succeed();
    }
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static int drops(GameTestHelper h,BlockPos at,Item item){return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(4),e->e.getItem().is(item)).stream().mapToInt(e->e.getItem().getCount()).sum();}
    private static LivingEntity mob(GameTestHelper h,EntityType<?> type,BlockPos at){var e=(LivingEntity)type.create(h.getLevel(),EntitySpawnReason.COMMAND);if(e instanceof Mob m)m.setNoAi(true);e.setNoGravity(true);e.setPos(Vec3.atBottomCenterOf(at));h.getLevel().addFreshEntity(e);return e;}
    private static List<CarcassEntity> bodies(GameTestHelper h,LivingEntity e){return h.getLevel().getEntitiesOfClass(CarcassEntity.class,e.getBoundingBox().inflate(4),b->e.getUUID().equals(b.source()));}
    private static void kill(GameTestHelper h,LivingEntity e){e.hurtServer(h.getLevel(),e.damageSources().genericKill(),1000);check(h,!e.isAlive(),"Real native lethal damage kills "+e.getType()+" health="+e.getHealth());}
    @GameTest public void threeMeatsUseNativeCampfireRightClickAndExactCookingDeadline(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);
        for(var pair:List.of(Map.entry(ModItems.GAME_MEAT,ModItems.COOKED_GAME_MEAT),Map.entry(ModItems.VENISON,ModItems.COOKED_VENISON),Map.entry(ModItems.SEAFOOD_MEAT,ModItems.COOKED_SEAFOOD_MEAT)))for(var hand:InteractionHand.values()){
            h.getLevel().removeBlock(at,false);var state=Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT,true);h.getLevel().setBlock(at,state,3);p.setItemInHand(hand,new ItemStack(pair.getKey(),2));var stack=p.getItemInHand(hand);var result=state.useItemOn(stack,h.getLevel(),p,hand,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));var be=(CampfireBlockEntity)h.getLevel().getBlockEntity(at);check(h,result.consumesAction()&&stack.getCount()==1&&be.getItems().getFirst().is(pair.getKey()),"Native campfire interaction consumes one actual raw item in either hand");int before=drops(h,at,pair.getValue());var cache=RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);for(int i=0;i<599;i++)CampfireBlockEntity.cookTick(h.getLevel(),at,state,be,cache);check(h,drops(h,at,pair.getValue())==before&&!be.getItems().getFirst().isEmpty(),"No early payout at599ticks");CampfireBlockEntity.cookTick(h.getLevel(),at,state,be,cache);check(h,be.getItems().getFirst().isEmpty()&&drops(h,at,pair.getValue())==before+1,"Exactly one cooked item appears at600ticks");
        }h.succeed();
    }
    @GameTest public void dolphinAndSquidDeathsCreateSeafoodBodiesAndRetainNativeInk(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));
        for(var type:List.of(EntityTypes.DOLPHIN,EntityTypes.SQUID,EntityTypes.GLOW_SQUID)){
            var e=mob(h,type,at);int count=Carcasses.meatCount(e);kill(h,e);var found=bodies(h,e);check(h,found.size()==1,"Each newly supported marine death creates exactly one carcass");var b=found.getFirst();check(h,b.getItem(0).is(ModItems.SEAFOOD_MEAT)&&b.getItem(0).getCount()==count&&b.clientVisual()!=null&&b.clientVisual().getType()==type,"Seafood count and native marine model belong to the actual species");if(type==EntityTypes.SQUID||type==EntityTypes.GLOW_SQUID)check(h,b.getItem(1).is(type==EntityTypes.SQUID?Items.INK_SAC:Items.GLOW_INK_SAC)&&b.getItem(1).getCount()>=1,"Native ink loot is preserved in the carcass");b.discard();e.discard();
        }h.succeed();
    }
    @GameTest public void dedicatedNativeFishDropsRemainAndBeesHaveNoCarcassWhileBatHasOneMeat(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));for(var pair:List.of(Map.entry(EntityTypes.COD,Items.COD),Map.entry(EntityTypes.SALMON,Items.SALMON),Map.entry(EntityTypes.TROPICAL_FISH,Items.TROPICAL_FISH),Map.entry(EntityTypes.PUFFERFISH,Items.PUFFERFISH))){var fish=mob(h,pair.getKey(),at);int before=drops(h,at,pair.getValue());check(h,!Carcasses.supported(fish)&&!Carcasses.seafood(fish),"Dedicated native fish stay on their original loot path");kill(h,fish);check(h,bodies(h,fish).isEmpty()&&drops(h,at,pair.getValue())>before&&drops(h,at,ModItems.SEAFOOD_MEAT)==0,"The original native fish item drops without a replacement body or seafood");fish.discard();}
        int before=drops(h,at,ModItems.GAME_MEAT);var bee=mob(h,EntityTypes.BEE,at);kill(h,bee);check(h,bodies(h,bee).isEmpty()&&drops(h,at,ModItems.GAME_MEAT)==before,"A bee produces no carcass or meat");bee.discard();var bat=mob(h,EntityTypes.BAT,at);kill(h,bat);var batBodies=bodies(h,bat);check(h,batBodies.size()==1&&batBodies.getFirst().getItem(0).is(ModItems.GAME_MEAT)&&batBodies.getFirst().getItem(0).getCount()==1&&drops(h,at,ModItems.GAME_MEAT)==before,"One bat death keeps its one wild meat in its carcass without an extra loose payout");h.succeed();
    }
    @GameTest public void standingBodySizeControlsNewMeatAndExistingCorpsesKeepTheirInventory(GameTestHelper h){
        for(var pair:List.of(Map.entry(EntityTypes.CHICKEN,1),Map.entry(EntityTypes.RABBIT,1),Map.entry(EntityTypes.COW,5),Map.entry(Wildlife.TYPES.get("deer"),7),Map.entry(Wildlife.TYPES.get("aurochs"),16))){var e=(LivingEntity)pair.getKey().create(h.getLevel(),EntitySpawnReason.COMMAND);check(h,Carcasses.meatCount(e)==pair.getValue(),"Size-based exact adult portions: "+pair.getKey());var b=Carcasses.create(h.getLevel(),e);check(h,b.getItem(0).getCount()==pair.getValue(),"New corpse receives the expected body-size quantity");b.setItem(0,new ItemStack(ModItems.GAME_MEAT,3));var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess());b.saveWithoutId(out);var loaded=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));check(h,loaded.getItem(0).getCount()==3,"Loading an existing carcass cannot recalculate or duplicate its remaining meat");b.discard();}
        var camel=EntityTypes.CAMEL.create(h.getLevel(),EntitySpawnReason.COMMAND);int standing=Carcasses.meatCount(camel);camel.setPose(Pose.SITTING);check(h,Carcasses.meatCount(camel)==standing,"Sitting does not change meat yield");h.succeed();
    }
    @GameTest public void oldAlcoholGetsFiveTimesTheVinegarDurationWithoutResettingElapsedTime(GameTestHelper h){
        long now=PotBrews.now(h.getLevel());for(String stage:List.of("beer","mead")){var s=PotBrews.create(stage);PotBrews.set(s,new PotBrew(stage,600,2400,now-10000,600,2400,now-4800,1200,4800,2));PotBrews.tick(s,h.getLevel());var b=PotBrews.content(s);check(h,b.stage().equals(stage)&&b.vinegarTotal()==24000&&b.vinegar()==4800&&b.vinegarStarted()==now-4800&&b.vinegarUses()==2,"Old in-flight timer keeps its start and elapsed ticks but uses a24000tick deadline");PotBrews.set(s,b.sour(now-23999,0,24000));PotBrews.tick(s,h.getLevel());check(h,PotBrews.alcohol(s),"One tick before the new deadline still remains alcohol");PotBrews.set(s,b.sour(now-24000,0,24000));PotBrews.tick(s,h.getLevel());check(h,PotBrews.content(s).stage().equals("vinegar"),"Exact new deadline completes vinegar");var finished=new PotBrew("vinegar",600,2400,now-10000,600,2400,now-4800,4800,4800,1);PotBrews.set(s,finished);PotBrews.tick(s,h.getLevel());check(h,PotBrews.content(s).equals(finished),"Already finished vinegar and doses are never reverted");}h.succeed();
    }
    @GameTest public void tribesmanReachMatchesTheActualPlayerWeaponRayAtAxesAndDiagonals(GameTestHelper h){
        var p=player(h);var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2)));var n=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"woodland",BlockPos.containing(at),false);n.setNoAi(true);n.setPos(at);h.getLevel().addFreshEntity(n);
        for(Item weapon:List.of(Items.STICK,ModItems.STONE_KNIFE,MetalWeapons.ITEMS.get("iron_longsword"),ModItems.STONE_SPEAR))for(double angle:new double[]{0,Math.PI/4,Math.PI/2})for(double distance:new double[]{2.8,3.4,3.75,4.0,4.25,4.75,5.1,5.5}){
            n.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));double dx=Math.cos(angle),dz=Math.sin(angle);p.setPos(at.add(dx*distance,0,dz*distance));p.setXRot(0);p.setYRot((float)Math.toDegrees(Math.atan2(dx,-dz)));p.setYHeadRot(p.getYRot());var range=p.getMainHandItem().get(net.minecraft.core.component.DataComponents.ATTACK_RANGE);if(range==null)range=net.minecraft.world.item.component.AttackRange.defaultFor(p);boolean hit=range.getClosesetHit(p,1,e->e==n) instanceof EntityHitResult;check(h,n.isWithinMeleeAttackRange(p)==hit,"Native player ray and tribesman eligibility match for "+weapon+" angle="+angle+" distance="+distance+" player="+hit);
        }n.discard();h.succeed();
    }
}
