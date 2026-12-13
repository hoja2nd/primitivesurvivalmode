package dev.primitivesurvival.test;

import dev.primitivesurvival.entities.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MountedAurochs276GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h,GameType mode){var p=(ServerPlayer)h.makeMockServerPlayer(mode);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static AbstractHorse horse(GameTestHelper h,ServerPlayer p,Vec3 at){var horse=net.minecraft.world.entity.EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setNoGravity(true);horse.setPos(at);h.getLevel().addFreshEntity(horse);horse.tameWithName(p);p.startRiding(horse);horse.positionRider(p);return horse;}
    private static PathfinderMob aurochs(GameTestHelper h,Vec3 at){var a=Wildlife.TYPES.get("aurochs").create(h.getLevel(),EntitySpawnReason.COMMAND);a.setNoAi(true);a.setNoGravity(true);a.setPos(at);h.getLevel().addFreshEntity(a);AnimalBrain.attach(a);return a;}
    private static void scan(PathfinderMob a){try{a.getSensing().tick();var m=AnimalBrain.class.getDeclaredMethod("search",long.class);m.setAccessible(true);m.invoke(AnimalBrain.get(a),a.level().getGameTime());}catch(Exception e){throw new AssertionError(e);}}
    @GameTest public void visibleHorseRevealsItsRiderWithoutRequiringTheRiderToBeIndividuallyVisible(GameTestHelper h){
        var base=h.absoluteVec(new Vec3(2,100,2));var p=player(h,GameType.SURVIVAL);var horse=horse(h,p,base.add(10,0,0));var a=aurochs(h,base);BlockPos beam=null;
        for(double t:new double[]{.6,.7,.8,.9}){var at=BlockPos.containing(a.getEyePosition().lerp(p.getEyePosition(),t));h.getLevel().setBlock(at,Blocks.STONE.defaultBlockState(),2);a.getSensing().tick();if(!a.getSensing().hasLineOfSight(p)&&a.getSensing().hasLineOfSight(horse)){beam=at;break;}h.getLevel().setBlock(at,Blocks.AIR.defaultBlockState(),2);}
        check(h,beam!=null,"A real upper beam hides the mounted player while the horse remains visible");scan(a);check(h,AnimalBrain.get(a).focus()==p&&AnimalBrain.get(a).state()==AnimalBrain.State.ATTACK,"Visible ridden horses reveal the survival rider as the intruder, without replacing the target with the horse");h.getLevel().setBlock(beam,Blocks.AIR.defaultBlockState(),2);a.discard();p.stopRiding();horse.discard();h.succeed();
    }
    @GameTest public void mountedHeightDoesNotShrinkTheExistingTwentyFiveBlockDetectionRadius(GameTestHelper h){
        var base=h.absoluteVec(new Vec3(2,100,2));var p=player(h,GameType.SURVIVAL);var horse=horse(h,p,base.add(24.99,0,0));var a=aurochs(h,base);
        check(h,a.distanceToSqr(p)>25*25&&a.distanceToSqr(horse)<25*25,"Rider height alone would put the same ground position outside the old spherical scan");scan(a);check(h,AnimalBrain.get(a).focus()==p,"The unchanged ground detection radius works at its mounted edge");a.discard();p.stopRiding();horse.setPos(base.add(25.1,0,0));p.startRiding(horse);horse.positionRider(p);a=aurochs(h,base);scan(a);check(h,AnimalBrain.get(a).focus()==null,"Riding never extends the configured twenty-five-block radius");a.discard();p.stopRiding();horse.discard();h.succeed();
    }
    @GameTest public void completeCoverCreativeImmunityAndScentMaskingStillApplyToRiders(GameTestHelper h){
        var base=h.absoluteVec(new Vec3(2,100,2));var p=player(h,GameType.SURVIVAL);var horse=horse(h,p,base.add(10,0,0));var a=aurochs(h,base);var wall=BlockPos.containing(base.add(5,0,0));for(int y=0;y<8;y++)for(int z=-1;z<=1;z++)h.getLevel().setBlock(wall.offset(0,y,z),Blocks.STONE.defaultBlockState(),2);scan(a);check(h,AnimalBrain.get(a).focus()==null,"A full wall hiding both rider and horse does not reveal the rider");a.discard();for(int y=0;y<8;y++)for(int z=-1;z<=1;z++)h.getLevel().setBlock(wall.offset(0,y,z),Blocks.AIR.defaultBlockState(),2);
        p.stopRiding();horse.setPos(base.add(13,0,0));p.startRiding(horse);horse.positionRider(p);ScentMasking.apply(p);a=aurochs(h,base);scan(a);check(h,AnimalBrain.get(a).focus()==null,"Scent masking still halves detection to12.5 blocks while riding");a.discard();p.removeAllEffects();p.stopRiding();horse.discard();
        var creative=player(h,GameType.CREATIVE);var mount=horse(h,creative,base.add(8,0,0));a=aurochs(h,base);scan(a);check(h,AnimalBrain.get(a).focus()==null,"A clearly visible creative rider keeps native immunity");a.discard();creative.stopRiding();mount.discard();h.succeed();
    }
}
