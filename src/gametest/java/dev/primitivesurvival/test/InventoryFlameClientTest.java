package dev.primitivesurvival.test;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.fire.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
public final class InventoryFlameClientTest implements FabricClientGameTest {
    private static volatile boolean probing;
    private static volatile String error;
    private static final AtomicInteger guiDraws=new AtomicInteger(),tiltedAvatars=new AtomicInteger();
    private static final Set<String> kinds=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private record Anchor(Vector3f at,Vector3f up){}
    private static final ThreadLocal<Anchor> ANCHOR=new ThreadLocal<>();
    public static void probeBefore(PoseStack pose,Vector3fc root){if(probing&&GuiFlameFrame.up()!=null)ANCHOR.set(new Anchor(pose.last().pose().transformPosition(root,new Vector3f()),GuiFlameFrame.up()));else ANCHOR.remove();}
    public static void probeAfter(PoseStack pose,Vector3fc root){var a=ANCHOR.get();if(a==null)return;ANCHOR.remove();var bottom=pose.last().pose().transformPosition(0,.5F,0,new Vector3f());var tip=pose.last().pose().transformPosition(0,0,0,new Vector3f());if(bottom.distance(a.at)>.002F||tip.sub(bottom).normalize().dot(a.up)<.9999F)error="GUI flame changed its anchor or points against the avatar/icon up basis";guiDraws.incrementAndGet();if(Math.abs(a.up.z)>.001F)tiltedAvatars.incrementAndGet();kinds.add(root.y()>.5F?"torch":root.z()<.4F?"stone":"bronze");}
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static ItemStack light(Item item){var s=new ItemStack(item);if(Lanterns.is(s)){long now=dev.primitivesurvival.fire.LightingClock.now();return Lanterns.ignite(Lanterns.refill(s,now),now);}return s;}
    private static void shaders(boolean on){try{var a=Class.forName("net.irisshaders.iris.api.v0.IrisApi");var config=a.getMethod("getConfig").invoke(a.getMethod("getInstance").invoke(null));config.getClass().getMethod("setShadersEnabledAndApply",boolean.class).invoke(config,on);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void gui(ClientGameTestContext c){c.getInput().pressKey(o->o.keyInventory);c.waitFor(mc->mc.gui.screen() instanceof InventoryScreen);c.getInput().setCursorPos(1,1);c.waitTicks(5);}
    private static void close(ClientGameTestContext c){c.getInput().pressKey(o->o.keyInventory);c.waitFor(mc->mc.gui.screen()==null);c.waitTicks(3);}
    private static int brightness(net.minecraft.client.Minecraft mc){int max=0;for(int x=-2;x<=2;x++)for(int y=0;y<=2;y++)for(int z=-2;z<=2;z++)max=Math.max(max,mc.level.getBrightness(LightLayer.BLOCK,mc.player.blockPosition().offset(x,y,z)));return max;}
    private static void math(){
        for(float tilt:new float[]{-20,0,20}){var frame=new Matrix4f().translate(100,80,0).scale(72,72,-72).rotateZ((float)Math.PI).rotateX((float)Math.toRadians(tilt));var pose=new PoseStack();pose.mulPose(frame);pose.rotateDegrees(Axis.ZP,65);pose.rotateDegrees(Axis.XP,40);var at=pose.last().pose().transformPosition(HeldCandleFlame.ROOT,new Vector3f());var old=GuiFlameFrame.push(frame);try{HeldCandleFlame.place(pose,3,false,new Matrix4f(),new Matrix4f());var bottom=pose.last().pose().transformPosition(0,.5F,0,new Vector3f());var tip=pose.last().pose().transformPosition(0,0,0,new Vector3f()).sub(bottom).normalize();check(bottom.distance(at)<.001F&&tip.dot(frame.transformDirection(0,1,0,new Vector3f()).normalize())>.9999F,"Tilted GUI avatar flame remains rooted and upright");}finally{GuiFlameFrame.restore(old);}}
        for(float x:new float[]{180,200,215})for(float z:new float[]{-25,0,25}){var pose=new PoseStack();BeltLanternLayer.attach(pose,x,z);var hook=pose.last().pose().transformPosition(.5F,15/16F,.5F,new Vector3f());check(hook.distance(new Vector3f(.25F,.55F,-.1F))<1e-5,"Belt sway rotates around the unchanged reference hip hook");}
        check(GuiFlameFrame.up()==null,"GUI scopes restore without leaking into world/first-person rendering");
        try{var m=TorchPoseClientTest.class.getDeclaredMethod("flameMath");m.setAccessible(true);m.invoke(null);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    @Override public void runTest(ClientGameTestContext c){
        math();boolean iris=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");TestWorldSave save;var deadline=new AtomicLong();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("0.26.2 unified offhand, inventory flames and belt lantern");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.getInventory().clearContent();p.getInventory().setItem(8,new ItemStack(ModItems.STONE_HAMMER));p.inventoryMenu.getCraftSlots().setItem(2,new ItemStack(ModItems.IRON_PIECE,2));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});c.waitTicks(8);gui(c);c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.METAL_NAIL));c.takeScreenshot("iron-fragment-one-to-four-nails-actual-e-inventory");
            c.runOnClient(mc->{var screen=(InventoryScreen)mc.gui.screen();var b=(ContainerScreenAccessor)screen;var s=mc.player.inventoryMenu.getResultSlot();var event=new MouseButtonEvent(b.primitive$getLeft()+s.x+8,b.primitive$getTop()+s.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitFor(mc->mc.player.inventoryMenu.getCarried().is(ModItems.METAL_NAIL));server.accept(p->{check(p.inventoryMenu.getCarried().getCount()==4&&p.inventoryMenu.getCraftSlots().getItem(2).getCount()==1&&p.getInventory().getItem(8).getDamageValue()==1,"Actual C2S craft consumes one fragment, outputs four nails and wears the hammer once");p.inventoryMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.getCraftSlots().clearContent();p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Torches.ITEM));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.inventoryMenu.broadcastChanges();});close(c);
            c.getInput().pressKey(o->o.keySwapOffhand);c.waitFor(mc->mc.player.getOffhandItem().is(Torches.ITEM)&&mc.player.getMainHandItem().is(ModItems.PRIMITIVE_SHIELD));c.getInput().pressKey(o->o.keySwapOffhand);c.waitFor(mc->mc.player.getOffhandItem().is(ModItems.PRIMITIVE_SHIELD));server.accept(p->check(p.inventoryMenu.slots.size()==51&&p.getOffhandItem().is(ModItems.PRIMITIVE_SHIELD)&&p.getMainHandItem().is(Torches.ITEM),"Native F swaps preserve both actual items and one offhand slot"));c.takeScreenshot("single-native-offhand-shield-and-main-torch");
            probing=true;for(boolean on:iris?new boolean[]{true,false}:new boolean[]{false}){
                if(iris)c.runOnClient(mc->shaders(on));c.waitTicks(8);
                for(var item:List.of(Torches.ITEM,Lanterns.STONE_ITEM,Lanterns.ITEM,ModItems.EMBER))for(var hand:InteractionHand.values()){
                    server.accept(p->{p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,light(item));p.getInventory().setItem(1,light(Lanterns.STONE_ITEM));p.getInventory().setItem(2,light(Lanterns.ITEM));p.inventoryMenu.broadcastChanges();});c.waitTicks(8);gui(c);c.takeScreenshot("e-avatar-upright-"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()+"-"+hand+"-shaders-"+on);c.runOnClient(mc->check(GuiFlameFrame.up()==null,"GUI submit scope is cleaned after each frame"));close(c);
                    if(hand==InteractionHand.MAIN_HAND&&item!=ModItems.EMBER){c.takeScreenshot("world-first-"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()+"-shaders-"+on);c.runOnClient(mc->{mc.options.fov().set(35);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.waitTicks(4);c.takeScreenshot("world-third-"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()+"-shaders-"+on);c.runOnClient(mc->{mc.options.fov().set(70);mc.options.setCameraType(CameraType.FIRST_PERSON);});}
                }
            }
            check(error==null&&guiDraws.get()>20&&tiltedAvatars.get()>5&&kinds.containsAll(Set.of("torch","stone","bronze")),"Actual GUI draw probes for every dynamic flame: "+error+" samples="+guiDraws+" avatar="+tiltedAvatars+" kinds="+kinds);
            if(iris)c.runOnClient(mc->shaders(true));server.accept(p->{p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_SPEAR));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));var lamp=light(Lanterns.ITEM);p.getInventory().setItem(9,lamp);deadline.set(lamp.get(ModComponents.LANTERN_DEADLINE));p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");p.inventoryMenu.broadcastChanges();});c.waitFor(mc->!BeltLanterns.display(mc.player).isEmpty());c.waitTicks(30);c.runOnClient(mc->{check(brightness(mc)>=8,"Stowed belt lamp alone illuminates native block light with both hands nonluminous");mc.options.fov().set(70);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.getInput().lookAt(0,0);c.waitTicks(6);c.takeScreenshot("belt-lantern-reference-hip-placement-and-native-light");
            var angles=new ArrayList<Float>();c.getInput().holdKey(o->o.keyUp);for(int i=0;i<14;i++){c.waitTicks(1);c.runOnClient(mc->angles.add(BeltLanternMotion.sample(mc.player.getUUID(),1)[0]));if(i==4||i==10)c.takeScreenshot("belt-real-walking-sway-"+i);}c.getInput().releaseKey(o->o.keyUp);check(Collections.max(angles)-Collections.min(angles)>.5F,"Actual walking drives damped belt sway: "+angles);c.getInput().pressKey(o->o.keyJump);c.waitTicks(7);c.takeScreenshot("belt-jump-impulse");c.waitTicks(18);c.getInput().holdShift();c.waitTicks(9);c.takeScreenshot("belt-crouching-torso-hook");c.getInput().releaseShift();c.waitTicks(45);
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.takeScreenshot("belt-and-flames-after-resource-reload");save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitFor(mc->!BeltLanterns.display(mc.player).isEmpty());c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getOffhandItem().is(ModItems.PRIMITIVE_SHIELD)&&p.getInventory().getItem(9).getCount()==1&&p.getInventory().getItem(9).get(ModComponents.LANTERN_DEADLINE)==deadline.get(),"Real disk reopen preserves the single native shield, finite lamp and original fuel deadline");});c.takeScreenshot("belt-and-single-offhand-after-real-disk-reopen");world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().getItem(9).set(ModComponents.LANTERN_DEADLINE,dev.primitivesurvival.fire.LightingClock.now()-1);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->BeltLanterns.display(mc.player).isEmpty());c.waitTicks(35);c.runOnClient(mc->check(brightness(mc)<3,"Expired belt lamp removes native dynamic light"));c.takeScreenshot("expired-belt-lamp-removes-model-and-light");
            world.getServer().runOnServer(srv->{var p=world.getConnection().getServerPlayer();p.teleportTo(.5,301,-1.5);for(int i=0;i<3;i++){var at=new BlockPos(-2+i*2,i==2?302:301,3);if(i==2)p.level().setBlock(at.above(),Blocks.STONE.defaultBlockState(),3);var block=i==1?Lanterns.STONE_BLOCK:Lanterns.BLOCK;var state=block.defaultBlockState().setValue(Lanterns.LIT,true).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING,i==2);p.level().setBlock(at,state,3);((Lanterns.LanternEntity)p.level().getBlockEntity(at)).set(light(i==1?Lanterns.STONE_ITEM:Lanterns.ITEM));}});c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.getInput().lookAt(new BlockPos(0,302,3));c.waitTicks(16);c.takeScreenshot("placed-standing-hanging-and-stone-shared-flames");}
        probing=false;PrimitiveSurvival.LOGGER.info("PRIMITIVE_INVENTORY_FLAME_262_OK actualE=true actualNailCraft=true nativeF=true singleOffhand=true guiFlameDraws={} tiltedAvatarDraws={} kinds={} iris={} beltSway=true beltLight=true resourceReload=true realDiskReopen=true expiration=true",guiDraws,tiltedAvatars,kinds,iris);
    }
}
