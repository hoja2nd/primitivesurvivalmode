package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.LogLeashVisual;
import dev.primitivesurvival.world.Pines;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LogLeash2866ClientTest implements FabricClientGameTest {
    private static final BlockPos LOG = new BlockPos(0, 221, 0);
    private static final Vec3 ANIMAL = new Vec3(2.5, 221, 1.5);
    private static final Vec3 PLAYER = new Vec3(0.5, 221, 3.5);

    @Override public void runTest(ClientGameTestContext context) {
        TestWorldSave save;
        var animal = new AtomicReference<Cow>();
        try (var world = context.worldBuilder().adjustSettings(ui -> ui.setName("Leash tied to a pine log")).create()) {
            save = world.getWorldSave();
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setGameMode(GameType.SURVIVAL);
                for (int x = -3; x <= 5; x++) for (int z = -3; z <= 5; z++) {
                    player.level().setBlock(new BlockPos(x, 220, z), Blocks.STONE.defaultBlockState(), 2);
                    for (int y = 221; y <= 224; y++) player.level().setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
                player.teleportTo(PLAYER.x, PLAYER.y, PLAYER.z);
                for(int y=0;y<4;y++)player.level().setBlockAndUpdate(LOG.above(y),Pines.LOG.defaultBlockState());
                var cow = EntityTypes.COW.create(player.level(), EntitySpawnReason.COMMAND);
                cow.setPos(ANIMAL);
                cow.setNoAi(true);
                cow.setPersistenceRequired();
                player.level().addFreshEntity(cow);
                animal.set(cow);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
            });
            int cowId = animal.get().getId();
            context.waitFor(mc -> mc.player.position().distanceToSqr(PLAYER) < 0.01 && mc.player.getMainHandItem().is(Items.LEAD)
                && mc.level.getEntity(cowId) instanceof Cow);
            lookAt(context, context.computeOnClient(mc -> mc.level.getEntity(cowId).getBoundingBox().getCenter()));
            context.waitFor(mc -> mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Cow);
            context.getInput().pressMouse(3);
            world.getServer().waitFor(server -> animal.get().getLeashHolder() == world.getConnection().getServerPlayer());

            lookAt(context, Vec3.atCenterOf(LOG));
            context.waitFor(mc -> mc.player.getMainHandItem().isEmpty()
                && mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(LOG));
            context.getInput().pressMouse(3);
            world.getServer().waitFor(server -> animal.get().getLeashHolder() instanceof LeashFenceKnotEntity knot && knot.getPos().equals(LOG));
            assertWrap(context,true);
            context.takeScreenshot("2866-centered-wrap-on-tree-trunk");
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksRender();
            var uuid = animal.get().getUUID();
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().level().getEntity(uuid) instanceof Cow cow
                && cow.getLeashHolder() instanceof LeashFenceKnotEntity knot && knot.getPos().equals(LOG));
            lookAt(context,Vec3.atCenterOf(LOG));
            context.waitFor(mc->mc.hitResult instanceof BlockHitResult hit&&hit.getBlockPos().equals(LOG));
            context.getInput().pressMouse(3);
            world.getServer().waitFor(server -> {
                var player = world.getConnection().getServerPlayer();
                return player.level().getEntity(uuid) instanceof Cow cow && cow.getLeashHolder() == player;
            });
            world.getServer().runOnServer(server -> {
                var level=world.getConnection().getServerPlayer().level();
                for(int y=1;y<4;y++)level.removeBlock(LOG.above(y),false);
                level.setBlockAndUpdate(LOG,Pines.LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
            });
            lookAt(context,Vec3.atCenterOf(LOG));
            context.waitFor(mc -> mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(LOG)
                && mc.level.getBlockState(LOG).getValue(BlockStateProperties.AXIS)==Direction.Axis.X);
            context.getInput().pressMouse(3);
            assertWrap(context,true);
            context.takeScreenshot("2866-centered-wrap-on-horizontal-log");
            context.getInput().pressMouse(3);
            world.getServer().waitFor(server -> {
                var player=world.getConnection().getServerPlayer();
                return player.level().getEntity(uuid) instanceof Cow cow&&cow.getLeashHolder()==player;
            });
            world.getServer().runOnServer(server->world.getConnection().getServerPlayer().level().setBlockAndUpdate(LOG,Blocks.OAK_FENCE.defaultBlockState()));
            context.waitFor(mc->mc.level.getBlockState(LOG).is(Blocks.OAK_FENCE)&&mc.hitResult instanceof BlockHitResult hit&&hit.getBlockPos().equals(LOG));
            context.getInput().pressMouse(3);
            assertWrap(context,false);
            context.takeScreenshot("2866-native-fence-leash-knot");
        }
        PrimitiveSurvival.LOGGER.info("LOG_LEASH_CLIENT_OK realLeadClick=true realLogClick=true diskReopen=true logUntie=true centeredHorizontalWrap=true nativeFenceKnot=true");
    }

    private static void assertWrap(ClientGameTestContext context,boolean log){
        context.waitFor(mc->mc.level.getEntitiesOfClass(Cow.class,new AABB(LOG).inflate(6)).stream().anyMatch(cow->
            cow.getLeashHolder() instanceof LeashFenceKnotEntity knot&&knot.getPos().equals(LOG)));
        context.runOnClient(mc->{
            var cow=mc.level.getEntitiesOfClass(Cow.class,new AABB(LOG).inflate(6)).getFirst();
            var knot=(LeashFenceKnotEntity)cow.getLeashHolder();
            var state=(LogLeashVisual.State)mc.getEntityRenderDispatcher().getRenderer(knot).createRenderState(knot,1);
            if((state.wrapOffset!=null)!=log)throw new AssertionError("Only logs use a wrap, and fences keep their native knot");
            var rope=mc.getEntityRenderDispatcher().getRenderer(cow).createRenderState(cow,1).leashStates.getFirst();
            var center=Vec3.atCenterOf(LOG);
            var expected=log?LogLeashVisual.attachmentOnWrap(center,rope.start):knot.getRopeHoldPosition(1);
            if(rope.end.distanceToSqr(expected)>.00001)throw new AssertionError("The actual leash ends at the wrap or native knot");
            int steps=LogLeashVisual.steps(rope,24);
            if(log&&Math.abs(steps-rope.start.distanceTo(rope.end)*16)>.5)throw new AssertionError("The connecting rope uses approximately one world pixel per step");
            if(!log&&steps!=24)throw new AssertionError("Fences retain vanilla rope sampling");
        });
    }

    private static void lookAt(ClientGameTestContext context, Vec3 target) {
        var angles = context.computeOnClient(mc -> {
            var delta = target.subtract(mc.player.getEyePosition());
            return new float[]{(float) Math.toDegrees(Math.atan2(-delta.x, delta.z)),
                (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)))};
        });
        context.getInput().lookAt(angles[0], angles[1]);
    }
}
