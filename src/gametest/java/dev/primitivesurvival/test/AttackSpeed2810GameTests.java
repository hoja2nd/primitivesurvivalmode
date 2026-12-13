package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.entities.AnimalBrainAccess;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
public final class AttackSpeed2810GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    public static TribalMeleeGoal goal(TribeNpc n){return (TribalMeleeGoal)((AnimalBrainAccess)(Object)n).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(TribalMeleeGoal.class::isInstance).findFirst().orElseThrow();}
    @GameTest public void everyEquippedWeaponAndNativeSpeedModifierMatchPlayersFullCharge(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));var at=h.absolutePos(new BlockPos(2,175,2));var items=new ArrayList<Item>();items.add(Items.AIR);BuiltInRegistries.ITEM.stream().filter(i->i.components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers().stream().anyMatch(e->e.attribute().equals(Attributes.ATTACK_SPEED))).forEach(items::add);
        for(boolean barbarian:new boolean[]{false,true}){var n=Mercenary288Cases.npc(h.getLevel(),barbarian,at.getX(),at.getY(),at.getZ());for(var item:items){p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));n.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));p.doTick();n.tick();check(h,Math.abs(n.getAttributeValue(Attributes.ATTACK_SPEED)-p.getAttributeValue(Attributes.ATTACK_SPEED))<1e-6,"Same native equipped attack-speed attribute for "+item+" barbarian="+barbarian);check(h,goal(n).attackIntervalTicks()==Math.max(1,net.minecraft.util.Mth.ceil(p.getCurrentItemAttackStrengthDelay())),"Same complete player recharge ticks for "+item+" barbarian="+barbarian);}var boost=new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HASTE,200,1);p.addEffect(new net.minecraft.world.effect.MobEffectInstance(boost));n.addEffect(new net.minecraft.world.effect.MobEffectInstance(boost));p.doTick();n.tick();check(h,goal(n).attackIntervalTicks()==Math.max(1,net.minecraft.util.Mth.ceil(p.getCurrentItemAttackStrengthDelay())),"Native haste modifier uses the same full-charge delay");var restored=Mercenary288Cases.reload(n);check(h,Math.abs(restored.getAttributeBaseValue(Attributes.ATTACK_SPEED)-4)<1e-6,"Saved NPC retains player base attack speed on native load");restored.discard();p.removeEffect(net.minecraft.world.effect.MobEffects.HASTE);n.discard();}h.succeed();
    }
    @GameTest(maxTicks=120) public void realHitsRespectEachWeaponAndRestartCannotBypassRecovery(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,180,2));for(int x=-2;x<=40;x++)for(int z=-2;z<=5;z++)w.setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);var npcs=new ArrayList<TribeNpc>();var targets=new ArrayList<net.minecraft.world.entity.animal.cow.Cow>();var goals=new ArrayList<TribalMeleeGoal>();var strikes=new ArrayList<List<Long>>();
        for(boolean barbarian:new boolean[]{false,true})for(Item item:new Item[]{ModItems.STONE_AXE,ModItems.STONE_KNIFE,Items.IRON_SPEAR,dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword")}){int x=npcs.size()*5;var n=Mercenary288Cases.npc(w,barbarian,at.getX()+x+.5,at.getY(),at.getZ()+.5);n.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item));n.tick();var cow=EntityTypes.COW.create(w,EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setNoGravity(true);cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(10000);cow.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);cow.setHealth(10000);cow.setPos(n.position().add(0,0,1.4));w.addFreshEntity(cow);n.setTarget(cow);var g=goal(n);g.start();npcs.add(n);targets.add(cow);goals.add(g);strikes.add(new ArrayList<>());}
        h.onEachTick(()->{for(int i=0;i<npcs.size();i++){var n=npcs.get(i);var cow=targets.get(i);var g=goals.get(i);cow.setPos(n.position().add(0,0,1.4));cow.setDeltaMovement(0,0,0);cow.setInvulnerableTime(0);cow.damageCooldownTime=0;float hp=cow.getHealth();g.tick();if(cow.getHealth()<hp)strikes.get(i).add(w.getGameTime());if(h.getTick()%3==0){g.stop();g.start();}}});
        h.runAtTickTime(100,()->{for(int i=0;i<npcs.size();i++){var hits=strikes.get(i);int interval=goals.get(i).attackIntervalTicks();check(h,hits.size()>=3,"Actual repeated hits for "+npcs.get(i).getMainHandItem());for(int k=1;k<hits.size();k++)check(h,hits.get(k)-hits.get(k-1)==interval,"Actual weapon recovery remains exact through repeated goal restarts: "+interval+" / "+hits);npcs.get(i).discard();targets.get(i).discard();}h.succeed();});
    }
}
