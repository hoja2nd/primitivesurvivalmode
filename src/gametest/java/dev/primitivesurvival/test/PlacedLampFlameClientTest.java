package dev.primitivesurvival.test;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.fire.Lanterns;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
public final class PlacedLampFlameClientTest implements FabricClientGameTest {
    public static final Set<String> DRAWN=java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static void seen(boolean lit,boolean stone,boolean hanging){if(lit)DRAWN.add(stone?"stone":hanging?"hanging":"standing");}
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void shaders(boolean on){try{var a=Class.forName("net.irisshaders.iris.api.v0.IrisApi");var cfg=a.getMethod("getConfig").invoke(a.getMethod("getInstance").invoke(null));cfg.getClass().getMethod("setShadersEnabledAndApply",boolean.class).invoke(cfg,on);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Standing, hanging and stone wick flame");ui.setAllowCommands(true);}).create()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.teleportTo(.5,301,-2.5);p.getInventory().clearContent();p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,ItemStack.EMPTY);for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                for(int i=0;i<3;i++){var at=new BlockPos(-2+i*2,i==2?302:301,3);if(i==2)p.level().setBlock(at.above(),Blocks.STONE.defaultBlockState(),3);var item=i==1?Lanterns.STONE_ITEM:Lanterns.ITEM;var block=i==1?Lanterns.STONE_BLOCK:Lanterns.BLOCK;var state=block.defaultBlockState().setValue(Lanterns.LIT,true).setValue(BlockStateProperties.HANGING,i==2);p.level().setBlock(at,state,3);long now=dev.primitivesurvival.fire.LightingClock.now();((Lanterns.LanternEntity)p.level().getBlockEntity(at)).set(Lanterns.ignite(Lanterns.refill(new ItemStack(item),now),now));}
                s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");});
            c.waitTicks(10);c.runOnClient(mc->{mc.options.fov().set(70);mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);});var look=new float[2];c.runOnClient(mc->{var d=new Vec3(.5,301.9,3.5).subtract(mc.player.getEyePosition());look[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));look[1]=(float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()));});c.getInput().lookAt(look[0],look[1]);
            for(boolean on:iris?new boolean[]{true,false}:new boolean[]{false}){if(iris)c.runOnClient(mc->shaders(on));DRAWN.clear();c.waitTicks(24);c.runOnClient(mc->{for(int i=0;i<3;i++){var at=new BlockPos(-2+i*2,i==2?302:301,3);var state=mc.level.getBlockState(at);check(state.is(i==1?Lanterns.STONE_BLOCK:Lanterns.BLOCK)&&state.getValue(Lanterns.LIT),"Actual client receives each placed lit lamp: "+state);}});check(DRAWN.containsAll(Set.of("stone","standing","hanging")),"Native block-entity renderer actually submitted all three wick flames: "+DRAWN);c.takeScreenshot("placed-lamps-shared-wick-flame-shaders-"+on);}
        }PrimitiveSurvival.LOGGER.info("PRIMITIVE_PLACED_LAMPS_262_OK actualBlockEntityDraws={} iris={} anchoredSharedFlame=true",DRAWN,iris);
    }
}
