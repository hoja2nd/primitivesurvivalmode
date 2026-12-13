package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Real client left-clicks from a dry bank into an enclosed pool. */
public final class SpearWaterClientTest implements FabricClientGameTest {
    private static final Vec3 BANK=new Vec3(.55,221,.5);
    private record Shot(String label,Item spear,EntityType<? extends Mob> target,double x,boolean wall,boolean hits) {}

    private static void check(boolean value,String detail){
        if(!value)throw new AssertionError(detail);
    }

    private static void pool(ServerPlayer p){
        var level=p.level();
        for(int x=-2;x<=9;x++)for(int z=-2;z<=2;z++)for(int y=218;y<=220;y++){
            boolean inside=x>=1&&x<=8&&Math.abs(z)<=1&&y>218;
            level.setBlock(new BlockPos(x,y,z),(inside?Blocks.WATER:Blocks.STONE).defaultBlockState(),3);
        }
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(BANK.x,BANK.y,BANK.z);
    }

    private static void verifyShot(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,Shot shot){
        var target=new AtomicReference<Mob>();
        server.accept(p->{
            var level=p.level();
            if(shot.wall)for(int y=221;y<=223;y++)level.setBlock(new BlockPos(1,y,0),Blocks.GLASS.defaultBlockState(),3);
            var mob=shot.target.create(level,EntitySpawnReason.COMMAND);
            check(mob!=null,"Pool target can spawn");
            mob.setPos(shot.x,219.9,.5);
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            target.set(mob);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(shot.spear));
            p.inventoryMenu.broadcastChanges();
        });
        c.waitFor(mc->mc.player.getMainHandItem().is(shot.spear)
            &&mc.level.getEntitiesOfClass(Mob.class,target.get().getBoundingBox().inflate(1)).stream().anyMatch(e->e.getUUID().equals(target.get().getUUID())));
        c.waitTicks(24);
        var point=new AtomicReference<Vec3>();
        float[] before=new float[1];
        server.accept(p->{
            var mob=target.get();
            check(!p.isInWater()&&p.onGround(),"Attacker stands dry on the bank");
            check(mob.isInWater()&&p.level().getFluidState(BlockPos.containing(mob.getEyePosition())).is(FluidTags.WATER),"Target is submerged");
            point.set(mob.getBoundingBox().getCenter());
            before[0]=mob.getHealth();
        });
        Revision2838ClientTest.aim(c,point.get());
        c.getInput().pressMouse(1);
        c.waitTicks(10);
        server.accept(p->{
            var mob=target.get();
            var wear=p.getMainHandItem().getDamageValue();
            float damage=before[0]-mob.getHealth();
            check(shot.hits?damage>0&&wear==1:damage==0&&wear==0,shot.label+" damage="+damage+" wear="+wear);
            PrimitiveSurvival.LOGGER.info("SPEAR_WATER_RESULT case={} healthBefore={} healthAfter={} wear={} dry=true submerged=true",
                shot.label,before[0],mob.getHealth(),wear);
            mob.discard();
        });
    }

    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{
            ui.setName("Spear from dry bank");
            ui.setAllowCommands(true);
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()){
            Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            server.accept(SpearWaterClientTest::pool);
            c.waitFor(mc->mc.player.position().distanceToSqr(BANK)<.01);
            world.getConnection().waitForChunksRender();
            for(var shot:List.of(
                new Shot("wooden-cod",Items.WOODEN_SPEAR,EntityTypes.COD,2.1,false,true),
                new Shot("stone-salmon",ModItems.STONE_SPEAR,EntityTypes.SALMON,2.5,false,true),
                new Shot("iron-squid",Items.IRON_SPEAR,EntityTypes.SQUID,2.6,false,true),
                new Shot("too-far",ModItems.STONE_SPEAR,EntityTypes.COD,7.5,false,false),
                new Shot("solid-glass",Items.IRON_SPEAR,EntityTypes.SQUID,2.6,true,false)
            ))verifyShot(c,server,shot);
        }
    }
}
