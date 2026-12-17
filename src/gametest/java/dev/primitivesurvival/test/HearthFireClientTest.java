package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.PrimitiveDifficultyClient;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.Choice;
import dev.primitivesurvival.furnace.NetherHeat;
import dev.primitivesurvival.metallurgy.Facilities;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

public final class HearthFireClientTest implements FabricClientGameTest {
    private static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    private static BlockPos at(boolean nether,int index){return new BlockPos(7+index,nether?150:250,8);}
    private static Container inventory(ServerLevel w,boolean nether,int index){
        return (Container)w.getBlockEntity(at(nether,index));
    }
    private static boolean matches(Minecraft mc,boolean nether,boolean lit,boolean soul){
        if(mc.level==null || mc.level.dimension()!=(nether?Level.NETHER:Level.OVERWORLD))return false;
        for(int i=0;i<2;i++){
            var state=mc.level.getBlockState(at(nether,i));
            if(!state.is(Facilities.BLOCKS[Facilities.SMALL+i]) || state.getValue(LIT)!=lit
                || state.getValue(NetherHeat.SOUL)!=soul || state.getLightEmission()!=(lit?12:0))return false;
        }
        return true;
    }
    private static void particles(Minecraft mc,BlockPos pos,BlockState state,Direction face){
        try{
            var pending=ParticleEngine.class.getDeclaredField("particlesToAdd");
            pending.setAccessible(true);
            var queue=(Queue<?>)pending.get(mc.particleEngine);
            int before=queue.size();
            var random=RandomSource.create(13);
            for(int n=0;n<96;n++)state.getBlock().animateTick(state,mc.level,pos,random);
            var added=queue.stream().skip(before).toList();
            // Keep the statistical sample out of the render pass and screenshots.
            queue.removeAll(added);
            if(!state.getValue(LIT)){
                check(added.isEmpty(),"Unlit hearth emitted particles");
                return;
            }
            var sprite=SingleQuadParticle.class.getDeclaredField("sprite");
            sprite.setAccessible(true);
            int smoke=0,flames=0;
            for(Object obj:added){
                if(obj instanceof SmokeParticle)smoke++;
                else if(obj instanceof FlameParticle){
                    flames++;
                    String id=((TextureAtlasSprite)sprite.get(obj)).contents().name().getPath();
                    check(id.contains("soul")==state.getValue(NetherHeat.SOUL),"Wrong flame "+id);
                }else throw new AssertionError("Unexpected particle "+obj);
                var box=((Particle)obj).getBoundingBox();
                var delta=box.getCenter().subtract(net.minecraft.world.phys.Vec3.atCenterOf(pos));
                double depth=delta.dot(face.getUnitVec3());
                double lateral=delta.dot(face.getClockWise().getUnitVec3());
                boolean small=state.is(Facilities.BLOCKS[Facilities.SMALL]);
                double y=box.minY-pos.getY();
                check(Math.abs(depth-.52)<.001 && Math.abs(lateral)<=(small?2:1.5)/16.0+.001
                    && y>=(small?4:4.75)/16.0-.001 && y<=(small?5:5.75)/16.0+.001,"Particle outside mouth "+face+" "+box);
            }
            int expected=state.is(Facilities.BLOCKS[Facilities.SMALL])?48:64;
            check(smoke==flames && Math.abs(flames-expected)<=15,"Expected smoke/flame pairs, got "+smoke+"/"+flames);
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
    }
    private static void inspect(ClientGameTestContext c,boolean nether,boolean lit,boolean soul,String phase){
        c.waitFor(mc->matches(mc,nether,lit,soul),700);
        c.runOnClient(mc->{
            for(int i=0;i<2;i++){
                var pos=at(nether,i);
                for(var face:Direction.Plane.HORIZONTAL){
                    var state=mc.level.getBlockState(pos).setValue(HORIZONTAL_FACING,face);
                    var parts=new ArrayList<BlockStateModelPart>();
                    mc.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(4),parts);
                    var contents=parts.stream().flatMap(part->part.getQuads(face).stream()).findFirst().orElseThrow().materialInfo().sprite().contents();
                    String expected="block/"+(i==0?"small":"large")+"_hearth_front"+(lit?soul?"_on_soul":"_on":"");
                    check(contents.name().getPath().equals(expected) && contents.width()==16 && contents.height()==16
                        && contents.isAnimated()==lit && (!lit || contents.getUniqueFrames().size()==8),"Sprite "+contents+" expected "+expected);
                    particles(mc,pos,state,face);
                }
            }
            PrimitiveSurvival.LOGGER.info("HEARTH_CLIENT_OK phase={} lit={} blue={} sizes=2 directions=4",phase,lit,soul);
        });
    }
    @Override public void runTest(ClientGameTestContext c){
        for(boolean nether:List.of(false,true)){
            var choice=nether?Choice.ANCIENT:Choice.PRIMITIVE;
            TestWorldSave save;
            try(var world=c.worldBuilder().adjustSettings(ui->{
                ui.setName("Hearth "+choice);
                ui.setAllowCommands(true);
                ui.setSeed("42");
                PrimitiveDifficultyClient.select(ui,choice);
            }).create()){
                world.getConnection().waitForChunksRender();
                c.setScreen(()->null);
                world.getServer().runOnServer(s->{
                    check(PrimitiveDifficulty.choice(s)==choice,"World profile");
                    var w=nether?s.getLevel(Level.NETHER):s.overworld();
                    var player=world.getConnection().getServerPlayer();
                    player.setGameMode(GameType.SPECTATOR);
                    player.teleportTo(w,8,at(nether,0).getY()-1,11.5,Set.of(),180,2,true);
                    for(int i=0;i<2;i++){
                        var pos=at(nether,i);
                        w.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
                        w.setBlockAndUpdate(pos,Facilities.BLOCKS[Facilities.SMALL+i].defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH));
                        inventory(w,nether,i).setItem(10,new ItemStack(nether?Items.NETHERRACK:Items.OAK_LOG));
                    }
                });
                inspect(c,nether,false,false,choice+"-cold");
                world.getConnection().waitForChunksRender();
                c.getInput().lookAt(180,2);
                world.getServer().runOnServer(s->{
                    var w=nether?s.getLevel(Level.NETHER):s.overworld();
                    for(int i=0;i<2;i++)inventory(w,nether,i).setItem(11,new ItemStack(ModItems.EMBER));
                });
                inspect(c,nether,true,false,choice+"-ignition");
                c.waitTicks(18);
                c.takeScreenshot("hearth-"+choice+"-orange");
                c.waitTicks(20);
                c.takeScreenshot("hearth-"+choice+"-orange-next");
                if(nether){
                    world.getServer().runOnServer(s->{
                        for(int i=0;i<2;i++)inventory(s.getLevel(Level.NETHER),true,i).setItem(10,new ItemStack(i==0?Items.SOUL_SAND:Items.SOUL_SOIL));
                    });
                    inspect(c,true,true,true,"soul-fuel");
                    c.waitTicks(18);
                    c.takeScreenshot("hearth-soul");
                    c.waitTicks(20);
                    c.takeScreenshot("hearth-soul-next");
                }
                save=world.getWorldSave();
            }
            try(var reopened=save.open()){
                reopened.getConnection().waitForChunksRender();
                inspect(c,nether,true,nether,choice+"-reopen");
                if(nether){
                    reopened.getServer().runOnServer(s->{
                        for(int i=0;i<2;i++)inventory(s.getLevel(Level.NETHER),true,i).setItem(10,new ItemStack(Items.NETHERRACK));
                    });
                    inspect(c,true,true,false,"back-to-netherrack");
                    reopened.getServer().runOnServer(s->{
                        for(int i=0;i<2;i++)inventory(s.getLevel(Level.NETHER),true,i).setItem(11,ItemStack.EMPTY);
                    });
                }
                inspect(c,nether,false,false,choice+"-out");
                // Stop new emissions immediately, then let the last vanilla particles finish.
                c.waitTicks(50);
                c.takeScreenshot("hearth-"+choice+"-off");
            }
        }
    }
}
