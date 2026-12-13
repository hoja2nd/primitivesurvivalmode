package dev.primitivesurvival.test;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class NpcVisual2846ClientTest implements FabricClientGameTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static float area(net.minecraft.client.model.geom.ModelPart.Vertex a,net.minecraft.client.model.geom.ModelPart.Vertex b,net.minecraft.client.model.geom.ModelPart.Vertex c){return new Vector3f(b.x()-a.x(),b.y()-a.y(),b.z()-a.z()).cross(new Vector3f(c.x()-a.x(),c.y()-a.y(),c.z()-a.z())).lengthSquared();}
    @SuppressWarnings({"rawtypes","unchecked"}) static void quadCheck(net.minecraft.client.Minecraft mc,UUID id,HumanoidArm side){
        var n=(Mob)Revision2839ClientTest.clientEntity(mc,id);var renderer=(net.minecraft.client.renderer.entity.LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(n);var state=(HumanoidRenderState)renderer.createRenderState();renderer.extractRenderState(n,state,1);var model=(HumanoidModel)renderer.getModel();model.setupAnim(state);var arm=side==HumanoidArm.LEFT?model.leftArm:model.rightArm;var upper=((ArmPartAccessor)(Object)arm).primitive$children().get("primitive_articulated_arm");check(upper!=null&&upper.visible,"Actual torch arm uses elbow geometry");int count=0;
        for(var part:List.of(upper,upper.getChild("elbow")))for(var cube:((ArmPartAccessor)(Object)part).primitive$cubes())for(var face:((SkinMeshCube)cube).faces()){var v=face.vertices();check(v.length==4&&area(v[0],v[1],v[2])>1e-8&&area(v[0],v[2],v[3])>1e-8,"Both halves of every real shader quad have nonzero area");float uv1=(v[1].u()-v[0].u())*(v[2].v()-v[0].v())-(v[1].v()-v[0].v())*(v[2].u()-v[0].u()),uv2=(v[2].u()-v[0].u())*(v[3].v()-v[0].v())-(v[2].v()-v[0].v())*(v[3].u()-v[0].u());check(Math.abs(uv1)>1e-9&&Math.abs(uv2)>1e-9,"Shader tangent UV basis is finite on both quad halves");count++;}check(count>=12,"Actual skin geometry checked, not an empty mesh");
    }
    @Override public void runTest(ClientGameTestContext c){
        var portraits=new ArrayList<UUID>();var idles=new ArrayList<UUID>();var min=new HashMap<UUID,Float>();var max=new HashMap<UUID,Float>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("F2 torch faces and steady idle heads2846");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);for(int x=-12;x<=92;x++)for(int z=-12;z<=12;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(3,223,-3);p.getAbilities().flying=true;p.onUpdateAbilities();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");int i=0;for(var type:List.of(Tribes.TYPES.get("tribesman"),Tribes.TYPES.get("pale_tribesman"),Tribes.TYPES.get("neanderthal"),EntityTypes.WANDERING_TRADER)){var n=(Mob)type.create(p.level(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(i++*4,221,0);n.setYRot(180);n.yBodyRot=n.yBodyRotO=180;n.setYHeadRot(180);p.level().addFreshEntity(n);n.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(dev.primitivesurvival.fire.Torches.ITEM));portraits.add(n.getUUID());}});world.getConnection().waitForChunksRender();c.waitTicks(15);
            for(int i=0;i<4;i++){int index=i;server.accept(p->p.teleportTo(index*4+2.8,223.1,-2.8));c.waitTicks(3);Revision2838ClientTest.aim(c,new Vec3(index*4,222,0));c.runOnClient(mc->quadCheck(mc,portraits.get(index),HumanoidArm.LEFT));c.takeScreenshot("2846-f2-high-oblique-no-black-torch-face-"+i);}
            server.accept(p->{for(var id:portraits)((Mob)p.level().getEntity(id)).setLeftHanded(true);p.teleportTo(6,223,3);});c.waitTicks(5);c.runOnClient(mc->{for(var id:portraits)quadCheck(mc,id,HumanoidArm.RIGHT);});Revision2838ClientTest.aim(c,new Vec3(6,222,0));c.takeScreenshot("2846-opposite-torch-hands-real-quad-normals");
            server.accept(p->{for(var id:portraits)p.level().getEntity(id).discard();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.teleportTo(40,221,-5);int i=0;for(String role:List.of("tribesman","pale_tribesman","neanderthal")){int x=i++*40;var n=Tribes.TYPES.get(role).create(p.level(),EntitySpawnReason.COMMAND);var home=new BlockPos(x,221,0);var camp=UUID.randomUUID();CampLedger.get(p.level()).generated(camp,p.level(),home,n.barbarian()?"neanderthal":n.pale()?"pale":"woodland",new CampSites(8,64,0,Map.of(),Map.of(),CampSites.Raid.EMPTY));n.configure(camp,n.barbarian()?"neanderthal":n.pale()?"pale":"woodland",home,false);n.setPos(Vec3.atBottomCenterOf(home));n.job(n.barbarian()?"warrior":"resident");n.nextWork=Long.MAX_VALUE;n.destination=home;n.behavior="research";try{var f=PaleVillageRoutine.class.getDeclaredField("focus");f.setAccessible(true);f.set(n.villageRoutine,home.south(3).below());}catch(Exception e){throw new AssertionError(e);}p.level().addFreshEntity(n);idles.add(n.getUUID());}});c.waitTicks(30);
            for(int sample=0;sample<60;sample++){c.waitTicks(2);server.accept(p->{for(var id:idles){var n=(TribeNpc)p.level().getEntity(id);min.merge(id,n.getXRot(),Math::min);max.merge(id,n.getXRot(),Math::max);}});}
            server.accept(p->{for(var id:idles){var n=(TribeNpc)p.level().getEntity(id);check(max.get(id)-min.get(id)<1&&Math.abs(max.get(id))>10,"Real stationary look control holds a nonzero pitch without repeated nodding: "+n.role()+" "+min.get(id)+".."+max.get(id));}dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_IDLE stableSpecies=3 samples=60 heldPitchMin={} heldPitchMax={}",min,max);});Revision2838ClientTest.aim(c,new Vec3(40,222,0));c.takeScreenshot("2846-steady-idle-head-with-held-gaze");
        }Revision2846Proof.write();dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("REVISION2846_VISUAL_OK actualNondegenerateShaderQuads=true bothHandsFourNPCs=true f2HighObliqueNight=true stableIdlePitch3=true");
    }
}
