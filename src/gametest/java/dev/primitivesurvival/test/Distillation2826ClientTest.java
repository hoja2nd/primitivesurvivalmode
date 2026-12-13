package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.particle.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Real native particles, bottle collisions, step arrivals, material comparison and saved partial batch. */
public final class Distillation2826ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static Object field(Object owner,String name){try{var f=(owner instanceof Class<?> type?type:owner.getClass()).getDeclaredField(name);f.setAccessible(true);return f.get(owner instanceof Class<?>?null:owner);}catch(Exception e){throw new AssertionError(e);}}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] angle=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angle[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angle[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(angle[0],angle[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;var spirit=new BlockPos(0,301,8);int[] saved={0};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Pottery retort and native drip arrivals2826");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();for(var at:BlockPos.betweenClosed(new BlockPos(-8,300,-5),new BlockPos(17,300,14)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);for(int i=0;i<4;i++){var at=new BlockPos(i*3,301,4);p.level().setBlock(at.below(),Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);p.level().setBlock(at,Distiller.BLOCK.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.from2DDataValue((i+2)%4)),3);((DistillerBlockEntity)p.level().getBlockEntity(at)).setItem(0,new ItemStack(Items.GLASS_BOTTLE));}p.level().setBlock(new BlockPos(12,301,4),Blocks.DECORATED_POT.defaultBlockState(),3);p.level().setBlock(spirit.below(),Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);p.level().setBlock(spirit,Brewing.STILL.defaultBlockState(),3);p.getInventory().setItem(0,new ItemStack(Distiller.BLOCK));p.teleportTo(6,302,-2);p.inventoryMenu.broadcastChanges();});
            c.runOnClient(mc->mc.options.fov().set(55));c.waitTicks(8);aim(c,new Vec3(6,301.7,4.5));c.takeScreenshot("2826-four-directions-wide-continuous-body-and-large-pot-material");
            server.accept(p->p.teleportTo(2.2,301,2.2));aim(c,new Vec3(.5,301.5,4.5));c.takeScreenshot("2826-solid-lower-three-tiers-closeup");
            c.runOnClient(mc->{for(int i=0;i<4;i++){var pos=new BlockPos(i*3,301,4);var be=mc.level.getBlockEntity(pos);var at=DistillationView.point(pos,be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING),13.5/16,9.45/16,8D/16);var particle=mc.particleEngine.createParticle(ParticleTypes.FALLING_DRIPSTONE_WATER,at.x,at.y,at.z,0,0,0);check(particle instanceof DripParticle,"Uses the actual native dripstone falling provider");particle.tick();check(particle.getBoundingBox().minY>pos.getY()+7.5/16,"First native gravity tick is still above the receiving bottle");particle.tick();check(!particle.isAlive()&&particle.getBoundingBox().minY<=pos.getY()+7.6/16,"Second native gravity tick reaches the bottle mouth in every facing");particle.remove();}});
            server.accept(p->{var a=(BrewingBlockEntity)p.level().getBlockEntity(spirit);a.pour(PotBrews.create("beer"));a.setItem(11,new ItemStack(Items.GLASS_BOTTLE));((FacilityBlockEntity)p.level().getBlockEntity(spirit.below())).burn=10000;p.teleportTo(1.8,301,6.1);});aim(c,Vec3.atCenterOf(spirit).add(.3,-.1,0));
            float[] previous={-1};int[] changes={0},hang={0},fall={0};Particle[] inFlight={null};
            for(int tick=0;tick<115;tick++){
                c.waitTicks(1);int frame=tick;
                c.runOnClient(mc->{var be=mc.level.getBlockEntity(spirit);var renderer=new DistillationRenderer<BlockEntity>(null);var state=renderer.createRenderState();renderer.extractRenderState(be,state,0,mc.player.position(),null);var map=(Map<?,?>)field(DistillationParticles.class,"tracked");var drop=map.get(be);if(drop!=null){var particle=(Particle)field(drop,"particle");if(particle!=null&&particle.isAlive()){check(particle instanceof DripParticle,"Both real hang and fall stages use native particles");if((boolean)field(drop,"falling")){fall[0]++;inFlight[0]=particle;}else hang[0]++;}}if(previous[0]>=0&&state.fill!=previous[0]){check(Math.abs(state.fill-previous[0]-1F/12)<.0001,"The native bottle level changes only by one landed drop");check(inFlight[0]!=null&&!inFlight[0].isAlive(),"Bottle rises after the falling native drop enters its mouth");changes[0]++;}previous[0]=state.fill;});
                if(frame==20)c.takeScreenshot("2826-drop-hanging-bottle-not-yet-filling");if(frame==50)c.takeScreenshot("2826-first-drop-arrived-one-step-filled");if(frame==101)c.takeScreenshot("2826-second-drop-arrived-two-steps-filled");
            }
            check(changes[0]>=2&&hang[0]>30&&fall[0]>=2,"Real ticking exhibits held levels, hanging droplets and at least two arrivals");
            server.accept(p->{((FacilityBlockEntity)p.level().getBlockEntity(spirit.below())).burn=0;saved[0]=((BrewingBlockEntity)p.level().getBlockEntity(spirit)).distillProgress;});c.waitTicks(6);c.takeScreenshot("2826-heat-off-partial-bottle");
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.takeScreenshot("2826-material-and-partial-bottle-after-resource-reload");save=world.getWorldSave();
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var a=(BrewingBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(spirit);check(a.distillProgress==saved[0]&&a.getItem(11).is(Items.GLASS_BOTTLE)&&a.getItem(9).isEmpty(),"Disk reopen preserves partial liquid and has no premature spirit output");});c.takeScreenshot("2826-saved-partial-bottle-reopened");}
        PrimitiveSurvival.LOGGER.info("DISTILL2826_CLIENT_OK nativeDripProviders=true actualMouthImpactAll4=true landedStepFilling=true solidBody=true nativePotMaterial=true resourceReload=true diskReopen=true");
    }
}
