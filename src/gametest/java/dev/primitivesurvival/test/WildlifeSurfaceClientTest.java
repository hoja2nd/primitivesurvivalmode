package dev.primitivesurvival.test;

import dev.primitivesurvival.client.WildAnimalRenderer;
import dev.primitivesurvival.client.SkinMeshCube;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.*;
import java.util.*;
import java.nio.file.*;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.joml.Vector3f;
import org.joml.Quaternionf;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

/** Records the actual baked faces, including native UV orientation, before close rendered inspection. */
public final class WildlifeSurfaceClientTest implements FabricClientGameTest {
    private record Face(String part,int cube,float[] normal,float[][] vertices,float[][] uv) {}
    private static final List<String> SPECIES=List.of("deer","boar","bear","aurochs","mouflon");
    private static List<Face> faces(String species,int phase){
        var root=WildAnimalRenderer.Model.layer(species).bakeRoot();var faces=new ArrayList<Face>();var stack=new PoseStack();
        var model = new WildAnimalRenderer.Model(root, species);
        if(phase>=0){
            var state=new WildAnimalRenderer.State();
            if(phase<4){state.walkAnimationPos=phase*1.2F;state.walkAnimationSpeed=.8F;}
            if(phase==4){state.yRot=45;state.xRot=15;}
            if(phase==5){state.yRot=-45;state.xRot=-15;}
            state.warning=phase==6;state.isBaby=phase==7;
            model.setupAnim(state);
            if(state.isBaby)stack.scale(.5F,.5F,.5F);
            if(phase==8)stack.rotate(new Quaternionf().rotationZ((float)Math.PI/2));
        }
        root.visit(stack,(pose,path,index,cube)->{
            if (phase==7 && species.equals("mouflon") && path.startsWith("/head/horns")) return;
            var polygons = cube instanceof SkinMeshCube mesh ? mesh.faces() : cube.polygons;
            for(var polygon:polygons){
                var normal=pose.normal().transform(new Vector3f(polygon.normal())).normalize();var vertices=new float[4][3];var uv=new float[4][2];
                for(int i=0;i<4;i++){var v=polygon.vertices()[i];var p=pose.pose().transformPosition(new Vector3f(v.worldX(),v.worldY(),v.worldZ())).mul(16);vertices[i]=new float[]{p.x,p.y,p.z};uv[i]=new float[]{v.u(),v.v()};}
                faces.add(new Face(path,index,new float[]{normal.x,normal.y,normal.z},vertices,uv));
            }
        });return faces;
    }
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static Object call(Object target,String method,Object... args){try{var type=target instanceof Class<?> c?c:target.getClass();for(var m:type.getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(method);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static Object iris(){try{return call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance");}catch(ClassNotFoundException e){throw new AssertionError(e);}}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] angles=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angles[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(angles[0],angles[1]);c.waitTicks(4);}
    private static void player(ServerPlayer p,double x,double y,double z){p.teleportTo(x,y,z);p.setDeltaMovement(Vec3.ZERO);p.getAbilities().flying=true;p.onUpdateAbilities();}
    private static double eyeY(String species){return switch(species){case "deer"->302.51;case "boar"->301.90;case "bear"->302.35;case "aurochs"->303.31;default->302.19;};}
    private static double faceZ(String species){return switch(species){case "bear"->2.31;case "aurochs"->3.04;case "mouflon"->1.3125;default->1.58;};}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{
            var report=new LinkedHashMap<String,List<Face>>();var animated=new LinkedHashMap<String,List<Face>>();
            for(String species:SPECIES){
                report.put(species,faces(species,-1));for(int phase=0;phase<9;phase++)animated.put(species+"/phase"+phase,faces(species,phase));
            }
            try{var gson=new GsonBuilder().setPrettyPrinting().create();Files.writeString(Path.of("wildlife-faces.json"),gson.toJson(report));Files.writeString(Path.of("wildlife-animated-faces.json"),gson.toJson(animated));}catch(java.io.IOException e){throw new AssertionError(e);}
        });
        if(Boolean.getBoolean("primitive.wildlifeAuditOnly")){c.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);c.waitTicks(3);return;}
        TestWorldSave saved;var active=new AtomicReference<WildAnimal>();var savedId=new AtomicReference<UUID>();
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Wildlife eyes and stable surfaces 0.13.1");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");for(int x=-12;x<=12;x++)for(int z=-12;z<=15;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);player(p,.5,301,6);});c.waitTicks(8);
            for(boolean shader:new boolean[]{true,false}){
                c.runOnClient(mc->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",shader));c.waitTicks(30);c.runOnClient(mc->check(Boolean.valueOf(shader).equals(call(iris(),"isShaderPackInUse")),"Actual shader toggle state"));
                for(String species:SPECIES){
                    server.accept(p->{if(active.get()!=null)active.get().discard();var a=Wildlife.TYPES.get(species).create(p.level(),EntitySpawnReason.COMMAND);a.setPos(.5,301,.5);a.setNoAi(true);a.setPersistenceRequired();a.setYRot(0);a.setYBodyRot(0);a.setYHeadRot(0);p.level().addFreshEntity(a);active.set(a);player(p,.5,eyeY(species)-1.62,species.equals("aurochs")?7:species.equals("bear")?5:4.5);});c.waitTicks(7);aim(c,new Vec3(.5,eyeY(species),faceZ(species)));c.takeScreenshot(species+"-front-vanilla-eyes-shader-"+shader);
                    for(int side:new int[]{-1,1}){
                        server.accept(p->player(p,.5+side*(species.equals("aurochs")?5:3.2),eyeY(species)-1.62,faceZ(species)));c.waitTicks(4);aim(c,new Vec3(.5,eyeY(species),faceZ(species)));c.takeScreenshot(species+"-side-"+side+"-eyes-and-overlaps-shader-"+shader);
                    }
                    server.accept(p->player(p,4.5,301,species.equals("aurochs")?6.5:5));c.waitTicks(3);aim(c,new Vec3(.5,species.equals("aurochs")?302.7:301.9,.8));c.takeScreenshot(species+"-whole-form-and-coat-shader-"+shader);
                    if(shader){
                        var start=new AtomicReference<Vec3>();var moved=new AtomicReference<Boolean>(false);server.accept(p->{start.set(active.get().position());active.get().setNoAi(false);});c.waitTicks(5);
                        for(int attempt=0;attempt<8&&!moved.get();attempt++){server.accept(p->active.get().getNavigation().moveTo(5,301,.5,1));c.waitTicks(6);server.accept(p->moved.set(active.get().position().distanceTo(start.get())>.2));}
                        server.accept(p->{check(moved.get(),"Actual native walking: "+species+" state="+AnimalBrain.get(active.get()).state()+" navigationDone="+active.get().getNavigation().isDone());active.get().setNoAi(true);active.get().getNavigation().stop();});c.takeScreenshot(species+"-actual-walking-joints");
                    }
                }
            }
            c.runOnClient(mc->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",true));c.waitTicks(30);
            server.accept(p->{savedId.set(active.get().getUUID());active.get().setBaby(true);player(p,3.5,301,4);});c.waitTicks(4);aim(c,new Vec3(.5,301.6,.8));c.takeScreenshot("mouflon-calf-eyes-and-stable-joints");
        }
        try(var world=saved.open()){
            world.getServer().runOnServer(s->{var a=(WildAnimal)world.getConnection().getServerPlayer().level().getEntity(savedId.get());check(a!=null&&a.isBaby(),"Same calf survives actual reopen with new visual resources");});c.waitTicks(8);aim(c,new Vec3(.5,301.6,.8));c.takeScreenshot("stable-model-eyes-after-actual-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_WILDLIFE_SURFACE_CLIENT_OK species=5 eyesFrontAndSides=true shaderOnAndOff=true nativeWalking=5 actualCalfReopen=true geometryAndAnimatedFacesExported=true");
    }
}
