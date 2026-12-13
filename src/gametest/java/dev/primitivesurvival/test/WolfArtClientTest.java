package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Checks the actual native variant renderer and loaded resources, then renders and reopens. */
public final class WolfArtClientTest implements FabricClientGameTest {
    private static final List<String> VARIANTS=List.of("pale","ashen","black","chestnut","rusty","snowy","spotted","striped","woods");
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static Object call(Object target,String method,Object... args){try{var type=target instanceof Class<?> c?c:target.getClass();for(var m:type.getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(method);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static Object iris(){try{return call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance");}catch(ClassNotFoundException e){throw new AssertionError(e);}}
    private static Wolf spawn(ServerPlayer p,String variant,boolean baby,double x){
        String nbt="{variant:\"minecraft:"+variant+"\",Age:"+(baby?-24000:0)+",NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}";
        p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"summon minecraft:wolf "+x+" 301 0.5 "+nbt);
        var wolf=p.level().getEntitiesOfClass(Wolf.class,new AABB(x-.2,300,0,x+.2,304,1)).getFirst();
        check(wolf.get(DataComponents.WOLF_VARIANT).unwrapKey().orElseThrow().identifier().getPath().equals(variant),"Summoned native variant "+variant);
        check(wolf.isBaby()==baby,"Actual native age");return wolf;
    }
    private static void aim(ClientGameTestContext c,Vec3 at){float[] angles=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angles[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(angles[0],angles[1]);c.waitTicks(3);}
    private static void camera(ServerPlayer p,Wolf wolf){p.teleportTo(wolf.getX()+1.1,wolf.getEyeY()-1.62,wolf.isBaby()?3:4);p.setDeltaMovement(Vec3.ZERO);p.getAbilities().flying=true;p.onUpdateAbilities();}
    private static void resource(ClientGameTestContext c,UUID id,String variant,boolean baby){
        c.runOnClient(mc->{
            var wolf=(Wolf)mc.level.getEntity(id);check(wolf!=null,"Actual client entity sync");
            var r=(WolfRenderer)mc.getEntityRenderDispatcher().getRenderer(wolf);var state=r.createRenderState(wolf,0);
            String name="wolf"+(variant.equals("pale")?"":"_"+variant)+"_angry"+(baby?"_baby":"")+".png";
            var texture=Identifier.parse("minecraft:textures/entity/wolf/"+name);
            check(state.texture.equals(texture)&&state.isAngry&&state.isBaby==baby&&Math.abs(state.scale-1.6)<.001,"Actual native texture, pose, age and preserved scale");
            try(var in=mc.getResourceManager().getResource(texture).orElseThrow().open()){
                var im=ImageIO.read(in);check(im.getWidth()==(baby?32:64)&&im.getHeight()==32,"Native resource dimensions");
                if(baby){for(int x:new int[]{6,9})check(im.getRGB(x,19)==0xffe3dd1a,"Loaded baby iris");}
                else{for(int x:new int[]{4,9})check(im.getRGB(x,6)==0xffe3dd1a,"Loaded adult yellow iris");for(int x:new int[]{5,8})check(im.getRGB(x,6)==0xff250303,"Loaded adult pupil");}
            }catch(java.io.IOException e){throw new AssertionError(e);}
        });
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        var active=new AtomicReference<Wolf>();var aim=new AtomicReference<Vec3>();var uuid=new AtomicReference<UUID>();var savedIds=new ArrayList<UUID>();TestWorldSave saved;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Wolf user eyes 0.13.3");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");for(int x=-8;x<=8;x++)for(int z=-8;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);});
            for(boolean shader:new boolean[]{true,false}){
                c.runOnClient(mc->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",shader));c.waitTicks(30);c.runOnClient(mc->check(Boolean.valueOf(shader).equals(call(iris(),"isShaderPackInUse")),"Actual shader toggle"));
                for(String variant:VARIANTS)for(boolean baby:new boolean[]{false,true}){
                    server.accept(p->{if(active.get()!=null)active.get().discard();var wolf=spawn(p,variant,baby,.5);active.set(wolf);uuid.set(wolf.getUUID());camera(p,wolf);aim.set(new Vec3(.5,wolf.getEyeY(),.5));});c.waitTicks(5);resource(c,uuid.get(),variant,baby);aim(c,aim.get());c.takeScreenshot(variant+"-"+(baby?"baby":"adult")+"-user-eyes-shader-"+shader);
                }
            }
            server.accept(p->{active.get().discard();var adult=spawn(p,"pale",false,.5);var baby=spawn(p,"black",true,3.5);savedIds.add(adult.getUUID());savedIds.add(baby.getUUID());camera(p,adult);});
        }
        try(var world=saved.open()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(UUID id:savedIds)check(p.level().getEntity(id) instanceof Wolf,"Same native wolf UUID after actual reopen");});c.waitTicks(8);
            resource(c,savedIds.get(0),"pale",false);resource(c,savedIds.get(1),"black",true);aim(c,new Vec3(.5,302,.5));c.takeScreenshot("wolf-art-after-actual-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_WOLF_ART_CLIENT_OK variants=9 adultAndBaby=18 actualNativeRendererAndResourcePixels=true shaderOnAndOff=true actualReopen=true scale1.6Preserved=true");
    }
}
