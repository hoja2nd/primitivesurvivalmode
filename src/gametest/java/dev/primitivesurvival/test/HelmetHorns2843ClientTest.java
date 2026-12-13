package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.HelmetHornModels;
import dev.primitivesurvival.equipment.HelmetHorns;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Inspect the actual armor layer and native rendered vertices, then walk and reopen the world. */
public final class HelmetHorns2843ClientTest implements FabricClientGameTest {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void shot(ClientGameTestContext c,String name){c.takeScreenshot("2843-horns-"+name);}
    @SuppressWarnings({"rawtypes","unchecked"})
    static int fit(net.minecraft.client.Minecraft mc,LivingEntity wearer){try{
        var renderer=(LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(wearer);
        var state=(HumanoidRenderState)renderer.createRenderState();renderer.extractRenderState(wearer,state,0);
        var field=LivingEntityRenderer.class.getDeclaredField("layers");field.setAccessible(true);
        var layer=((List<?>)field.get(renderer)).stream().filter(HumanoidArmorLayer.class::isInstance).findFirst().orElseThrow();
        var select=HumanoidArmorLayer.class.getDeclaredMethod("getArmorModel",HumanoidRenderState.class,EquipmentSlot.class);select.setAccessible(true);
        var create=HelmetHornModels.class.getDeclaredMethod("create",String.class,HumanoidModel.class);create.setAccessible(true);
        int checks=0;
        for(String kind:List.of("aurochs","deer"))for(boolean baby:new boolean[]{false,true}){
            state.isBaby=baby;
            var armor=(HumanoidModel<HumanoidRenderState>)select.invoke(layer,state,EquipmentSlot.HEAD);
            var horns=(HumanoidModel<HumanoidRenderState>)create.invoke(null,kind,armor);
            armor.setupAnim(state);horns.setupAnim(state);
            var armorPose=new PoseStack();armor.root().translateAndRotate(armorPose);armor.head.translateAndRotate(armorPose);
            var hornPose=new PoseStack();horns.root().translateAndRotate(hornPose);horns.head.translateAndRotate(hornPose);
            check(armorPose.last().pose().equals(hornPose.last().pose(),.00001F),"Head pivots match actual armor while moving/baby/stand: "+kind+" armor="+armor.getClass()+" baby="+baby);
            var inverse=new Matrix4f(armorPose.last().pose()).invert();
            float[] box={Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY};
            var rootPose=new PoseStack();armor.root().translateAndRotate(rootPose);
            armor.head.visit(rootPose,(pose,path,index,cube)->{if(path.contains("hat"))return;for(var face:cube.polygons)for(var v:face.vertices()){
                var p=new Vector3f(v.x()/16,v.y()/16,v.z()/16);pose.pose().transformPosition(p);inverse.transformPosition(p);p.mul(16);
                box[0]=Math.min(box[0],p.x);box[1]=Math.min(box[1],p.y);box[2]=Math.min(box[2],p.z);box[3]=Math.max(box[3],p.x);box[4]=Math.max(box[4],p.y);box[5]=Math.max(box[5],p.z);
            }});
            check(Float.isFinite(box[0]),"Actual head shell has native rendered vertices");
            for(int side:new int[]{-1,1}){
                var part=horns.head.getChild("horn_"+side);var transform=new PoseStack();part.translateAndRotate(transform);
                if(kind.equals("deer")){
                    check(Math.abs(part.z-part.zScale-box[2]-.12F)<.00002,"Antler roots remain on top with front edge inset, not the helmet front face");
                    check(part.z<(box[2]+box[5])/2,"Antler roots moved into the front half of the top");
                }else check(Math.abs(part.z-(box[2]+box[5])/2)<.00002,"Aurochs attachment keeps its previous depth");
                var corners=new ArrayList<Vector3f>();
                for(int[] sign:new int[][]{{-1,-1},{1,-1},{1,1},{-1,1}}){
                    var v=kind.equals("aurochs")?new Vector3f(sign[0]*1.5F,sign[1]*1.5F,1.5F):new Vector3f(sign[0],0,sign[1]);
                    v.div(16);transform.last().pose().transformPosition(v);v.mul(16);corners.add(v);
                    if(kind.equals("aurochs")){
                        float edge=side<0?box[0]:box[3];check(Math.abs(v.x-(edge-side*.04F))<.00002,"Whole cut face rests inside side shell: "+kind);
                        check(v.y>=box[1]&&v.y<=box[4]&&v.z>=box[2]&&v.z<=box[5],"All four corners of broad side attachment lie on helmet");
                    }else{
                        check(Math.abs(v.y-(box[1]+.04F))<.00002,"Whole antler base rests inside top shell");
                        check(v.x>=box[0]&&v.x<=box[3]&&v.z>=box[2]&&v.z<=box[5],"All four corners of broad top attachment lie on helmet");
                    }
                }
                float area=new Vector3f(corners.get(1)).sub(corners.get(0)).cross(new Vector3f(corners.get(3)).sub(corners.get(0))).length();
                check(Math.abs(area-(kind.equals("aurochs")?5.76F:2.89F))<.0001,"Full root area is 6.25 times previous size");
                check(Math.abs(part.xScale-(kind.equals("aurochs")?.8F:.85F))<.00001,"Linear scale is 2.5 times previous size");
                if(kind.equals("aurochs"))check(part.xRot==0&&part.zRot==0&&Math.abs(part.yRot+side*(float)Math.PI/2)<.00001,"Aurochs helmet mounting angle differs from live animal");
                checks++;
            }
        }
        return checks;
    }catch(ReflectiveOperationException e){throw new RuntimeException(e);}}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.fov().set(55);mc.options.setCameraType(CameraType.FIRST_PERSON);});
        var ids=new ArrayList<UUID>();var counts=new int[2];TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("284342");ui.setName("Wide horn attachment QA2843");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                for(int x=-13;x<=28;x++)for(int z=-9;z<=20;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                int index=0;for(var holder:BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.HEAD_ARMOR))for(String kind:List.of("aurochs","deer")){
                    var stand=EntityTypes.ARMOR_STAND.create(p.level(),EntitySpawnReason.COMMAND);stand.setPos(-9+(index%6)*3.5,301,5+(index/6)*4);stand.setYRot(180);stand.setItemSlot(EquipmentSlot.HEAD,HelmetHorns.finish(new ItemStack(holder),kind));p.level().addFreshEntity(stand);ids.add(stand.getUUID());index++;
                }counts[0]=index/2;p.teleportTo(-.25,304,-8);
            });world.getConnection().waitForChunksRender();c.waitTicks(15);
            c.runOnClient(mc->{for(UUID id:ids){var stand=(ArmorStand)mc.level.getEntity(id);check(stand!=null,"Every displayed helmet reached real client");counts[1]+=fit(mc,stand);}});
            Revision2838ClientTest.aim(c,new Vec3(-.25,302,10));shot(c,"all-helmets-both-kinds-wide-roots");
            for(int index:new int[]{1,9}){
                UUID id=ids.get(index);var at=c.computeOnClient(mc->mc.level.getEntity(id).position());
                server.accept(p->p.teleportTo(at.x,301,at.z-2.8));c.waitTicks(5);Revision2838ClientTest.aim(c,at.add(0,1.9,0));shot(c,"front-helmet-"+index);
                server.accept(p->p.teleportTo(at.x+2.8,302,at.z));c.waitTicks(5);Revision2838ClientTest.aim(c,at.add(0,1.85,0));shot(c,"side-top-root-helmet-"+index);
            }
            server.accept(p->{p.teleportTo(19,301,0);p.setItemSlot(EquipmentSlot.HEAD,HelmetHorns.finish(new ItemStack(Items.IRON_HELMET),"deer"));});c.waitTicks(5);
            c.runOnClient(mc->{mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);counts[1]+=fit(mc,mc.player);});c.getInput().lookAt(30,-25);c.waitTicks(5);shot(c,"player-turned-head");
            c.getInput().holdKey(o->o.keyShift);c.waitTicks(6);c.runOnClient(mc->counts[1]+=fit(mc,mc.player));shot(c,"player-crouching");c.getInput().releaseKey(o->o.keyShift);
            server.accept(p->{p.teleportTo(25.5,301,.5);p.setItemSlot(EquipmentSlot.HEAD,HelmetHorns.finish(new ItemStack(Items.IRON_HELMET),"deer"));for(int z=-1;z<=8;z++){for(int x:new int[]{24,26})for(int y=301;y<=302;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),3);p.level().setBlock(new BlockPos(25,303,z),Blocks.STONE.defaultBlockState(),3);}});
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.getInput().lookAt(0,0);c.getInput().holdKey(o->o.keyUp);c.waitTicks(25);c.getInput().releaseKey(o->o.keyUp);server.accept(p->check(p.getZ()>3,"Real movement input passes unchanged one-wide two-high corridor"));shot(c,"real-corridor-input");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(15);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(UUID id:ids){var n=(ArmorStand)p.level().getEntity(id);check(n!=null&&!HelmetHorns.kind(n.getItemBySlot(EquipmentSlot.HEAD)).isEmpty(),"Every helmet retains decoration after actual disk reopen");}p.teleportTo(-.25,304,-8);});c.waitTicks(12);
            c.runOnClient(mc->{for(UUID id:ids)counts[1]+=fit(mc,(ArmorStand)mc.level.getEntity(id));});Revision2838ClientTest.aim(c,new Vec3(-.25,302,10));shot(c,"real-disk-reopen-all-attachments");
        }
        Revision2843Proof.write();PrimitiveSurvival.LOGGER.info("REVISION2843_HORNS_OK helmets={} kinds=2 rootFaceChecks={} topFrontInset=true allFourCornersAttached=true linearScale=2.5 rootAreaScale=6.25 differentAurochsAngle=true playerCrouching=true actualCorridorInput=true realDiskReopen=true",counts[0],counts[1]);
    }
}
