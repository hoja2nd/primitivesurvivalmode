package dev.primitivesurvival.test;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.GreekUpperArmorModels;
import dev.primitivesurvival.equipment.ArmShield;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

public final class ArmorRedesignClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static Item item(String metal,String piece){return dev.primitivesurvival.crafting.RecipeCatalog.item((metal.equals("iron")||metal.equals("gold")?"minecraft:":"primitive_survival:")+(metal.equals("gold")?"golden":metal)+"_"+piece);}
    private static Object call(Object target,String method,Object...args){try{var type=target instanceof Class<?> c?c:target.getClass();for(var m:type.getMethods())if(m.getName().equals(method)&&m.getParameterCount()==args.length)return m.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(method);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static Object iris(){try{return call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance");}catch(ClassNotFoundException e){throw new AssertionError(e);}}
    private record Face(String part,float[][] vertices,float[][] uv){}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{
            var faces=new LinkedHashMap<String,List<Face>>();
            for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST}){
                var model=GreekUpperArmorModels.create(slot);var result=new ArrayList<Face>();
                model.root().visit(new PoseStack(),(pose,path,index,cube)->{for(var polygon:cube.polygons){float[][] xyz=new float[4][],uv=new float[4][];for(int i=0;i<4;i++){var v=polygon.vertices()[i];var p=pose.pose().transformPosition(new Vector3f(v.worldX(),v.worldY(),v.worldZ())).mul(16);xyz[i]=new float[]{p.x,p.y,p.z};uv[i]=new float[]{v.u(),v.v()};}result.add(new Face(path,xyz,uv));}});
                check(result.size()==6,"Exactly one visible user shell per equipment slot; hidden arms, hat and mannequin are excluded");faces.put(slot==EquipmentSlot.HEAD?"head":"body",result);
            }
            try{Files.writeString(Path.of("armor-faces.json"),new GsonBuilder().setPrettyPrinting().create().toJson(faces));}catch(java.io.IOException e){throw new AssertionError(e);}
        });
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("User fitted armor four metals 0.15.5");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(0,301,0);p.getInventory().clearContent();ArmShield.set(p,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});world.getConnection().waitForChunksRender();c.getInput().lookAt(0,0);
            for(boolean shader:new boolean[]{true,false}){
                c.runOnClient(mc->call(call(iris(),"getConfig"),"setShadersEnabledAndApply",shader));c.waitTicks(22);c.runOnClient(mc->check(Boolean.valueOf(shader).equals(call(iris(),"isShaderPackInUse")),"Actual shader state"));
                for(String metal:new String[]{"bronze","brass","iron","gold"}){
                    server.accept(p->{p.teleportTo(0,301,0);p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item(metal,"helmet")));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(item(metal,"chestplate")));});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(8);
                    c.runOnClient(mc->{var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=new AvatarRenderState();renderer.extractRenderState(mc.player,state,1);check(!state.showHat,"Fitted helmet stays over the skin's bulky outer hat layer");});
                    c.takeScreenshot(metal+"-fitted-front-shader-"+shader);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));c.waitTicks(3);c.takeScreenshot(metal+"-fitted-back-shader-"+shader);
                    if(shader){c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(3);c.takeScreenshot(metal+"-fitted-inventory-icons");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(2);}
                }
            }
            c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.getInput().holdKey(o->o.keyUp);c.waitTicks(10);c.takeScreenshot("native-walking-fitted-cuirass");c.getInput().releaseKey(o->o.keyUp);c.getInput().holdKey(o->o.keyShift);c.waitTicks(6);c.takeScreenshot("native-crouching-fitted-neck-and-body");c.getInput().releaseKey(o->o.keyShift);c.waitTicks(4);
            server.accept(p->{var wolf=EntityTypes.WOLF.create(p.level(),EntitySpawnReason.COMMAND);wolf.setPos(p.position().add(0,0,2));p.setHealth(20);p.setInvulnerableTime(0);p.damageCooldownTime=0;p.hurtServer(p.level(),p.damageSources().mobAttack(wolf),6);check(p.getHealth()<20&&p.getHealth()>14,"Peaceful animal damage still uses native armor reduction");check(p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()>0,"Native armor wear remains active");p.getItemBySlot(EquipmentSlot.CHEST).setDamageValue(7);});
            var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.waitTicks(6);c.takeScreenshot("fitted-gold-after-resource-reload");save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getItemBySlot(EquipmentSlot.HEAD).is(Items.GOLDEN_HELMET)&&p.getItemBySlot(EquipmentSlot.CHEST).is(Items.GOLDEN_CHESTPLATE)&&p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==7,"Actual disk reopen preserves native item IDs and exact wear");check(p.getItemBySlot(EquipmentSlot.LEGS).isEmpty()&&p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),"No new lower armor");});c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(4);c.takeScreenshot("fitted-gold-after-actual-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ARMOR_REDESIGN_CLIENT_OK metals=4 userShells=2 nativeBakedFaces=12 shaderOnOff=true frontBack=true nativeWear=true walkingCrouching=true resourceReload=true actualDiskReopen=true");
    }
}
