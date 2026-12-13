package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.entities.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class AurochsShieldGameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();p.setInvulnerableTime(0);p.damageCooldownTime=0;p.setHealth(p.getMaxHealth());p.setYRot(0);p.setYHeadRot(0);return p;}
    private static MeleeAttackGoal goal(PathfinderMob a){return (MeleeAttackGoal)((AnimalBrainAccess)a).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof MeleeAttackGoal).findFirst().orElseThrow();}
    private static void floor(GameTestHelper h){for(int x=0;x<8;x++)for(int z=0;z<10;z++)h.getLevel().setBlock(h.absolutePos(new BlockPos(x,0,z)),Blocks.STONE.defaultBlockState(),2);}
    private static ItemStack shield(){var s=new ItemStack(ModItems.PRIMITIVE_SHIELD);var b=s.get(DataComponents.BLOCKS_ATTACKS);s.set(DataComponents.BLOCKS_ATTACKS,new BlocksAttacks(0,b.disableCooldownScale(),b.damageReductions(),b.itemDamage(),b.bypassedBy(),b.blockSound(),b.disableSound()));return s;}
    @GameTest public void blockedAurochsKeepsApproachingInsideTheOuterMeleeBoundary(GameTestHelper h){
        floor(h);var p=player(h);p.setPos(h.absoluteVec(new Vec3(3.5,1,2)));var shield=shield();p.setItemInHand(InteractionHand.OFF_HAND,shield);p.startUsingItem(InteractionHand.OFF_HAND);
        var a=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);a.setPos(h.absoluteVec(new Vec3(3.5,1,5.7)));a.setOnGround(true);a.setYRot(180);a.setYHeadRot(180);a.setLastHurtByMob(p);AnimalBrain.tick(a);
        check(h,a.isWithinMeleeAttackRange(p)&&!a.getBoundingBox().inflate(.3,0,.3).intersects(p.getBoundingBox()),"Fixture is inside native reach but outside stable close contact");
        var goal=goal(a);goal.start();a.getMoveControl().setWantedPosition(p.getX(),p.getY(),p.getZ(),1.2);goal.tick();
        check(h,p.getHealth()==p.getMaxHealth()&&shield.getDamageValue()==14,"The actual native aurochs attack is blocked and wears the shield exactly once");
        check(h,a.getTarget()==p&&AnimalBrain.get(a).state()==AnimalBrain.State.ATTACK&&a.getMoveControl().hasWanted(),"A blocked aurochs retains aggression and short approach steering at the outer edge");
        goal.stop();h.succeed();
    }
    @GameTest public void aurochsContactHysteresisResumesBeforeLosingNativeReach(GameTestHelper h){
        floor(h);var p=player(h);var a=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);a.setPos(h.absoluteVec(new Vec3(3.5,1,5.7)));a.setOnGround(true);a.setYRot(180);a.setYHeadRot(180);p.setPos(h.absoluteVec(new Vec3(3.5,1,2.45)));a.setLastHurtByMob(p);AnimalBrain.tick(a);var goal=goal(a);goal.start();
        a.getMoveControl().setWantedPosition(p.getX(),p.getY(),p.getZ(),1.2);goal.tick();check(h,a.getNavigation().isDone()&&!a.getMoveControl().hasWanted(),"Close contact stops movement without pushing through the defender");
        p.setPos(h.absoluteVec(new Vec3(3.5,1,2.27)));a.getMoveControl().setWantedPosition(p.getX(),p.getY(),p.getZ(),1.2);goal.tick();check(h,a.getNavigation().isDone()&&!a.getMoveControl().hasWanted(),"Small separation keeps the stable stance instead of rapid stop/start chatter");
        p.setPos(h.absoluteVec(new Vec3(3.5,1,2.05)));check(h,a.isWithinMeleeAttackRange(p),"The defender remains inside unchanged native attack range");goal.tick();check(h,a.getMoveControl().hasWanted()||!a.getNavigation().isDone(),"Counterattack separation immediately resumes approach before reach is lost");goal.stop();
        for(var type:java.util.List.of(EntityTypes.WOLF,Wildlife.TYPES.get("boar"),Wildlife.TYPES.get("bear"))){
            p.setHealth(p.getMaxHealth());p.damageCooldownTime=0;p.setInvulnerableTime(0);
            var other=(PathfinderMob)type.create(h.getLevel(),EntitySpawnReason.COMMAND);other.setPos(h.absoluteVec(new Vec3(3.5,1,4)));other.setOnGround(true);p.setPos(other.getX(),other.getY(),other.getBoundingBox().maxZ+.9);other.setLastHurtByMob(p);AnimalBrain.tick(other);var melee=goal(other);other.getMoveControl().setWantedPosition(p.getX(),p.getY(),p.getZ(),1.2);melee.tick();check(h,other.isWithinMeleeAttackRange(p)&&!other.getMoveControl().hasWanted(),"Other animals retain their previous in-reach hold: "+type);melee.stop();
        }h.succeed();
    }
}
