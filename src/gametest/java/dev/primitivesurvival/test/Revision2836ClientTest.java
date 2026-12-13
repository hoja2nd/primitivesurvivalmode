package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class Revision2836ClientTest implements FabricClientGameTest {
    private static final String VISUAL_REVISION=System.getProperty("primitive.visualRevision","2836");
    private static void shot(ClientGameTestContext c,String name){c.takeScreenshot(name.replace("2836",VISUAL_REVISION));}
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static void aim(ClientGameTestContext c,Vec3 target){float[] a=c.computeOnClient(mc->{var v=target.subtract(mc.player.getEyePosition());return new float[]{(float)Math.toDegrees(Math.atan2(-v.x,v.z)),(float)-Math.toDegrees(Math.atan2(v.y,Math.hypot(v.x,v.z)))};});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");mc.options.fov().set(70);reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2836");ui.setName("Combat and native shield QA 2836");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();for(int x=-9;x<=9;x++)for(int z=-9;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.level().setBlock(new BlockPos(-2,301,3),dev.primitivesurvival.world.Geology.ORES.get("opal_ore").defaultBlockState(),3);p.getInventory().setItem(0,new ItemStack(Minerals.ROUGH_OPAL,16));p.getInventory().setItem(1,new ItemStack(Minerals.ROUGH_GARNET));p.getInventory().setItem(2,MeteoricFinish.finish(new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword"))));p.getInventory().setItem(3,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.inventoryMenu.broadcastChanges();});
            world.getConnection().waitForChunksRender();c.getInput().lookAt(0,0);c.waitTicks(15);shot(c,"2836-opal-native-glint-held-and-ore");
            c.runOnClient(mc->{check(mc.player.getMainHandItem().is(Minerals.ROUGH_OPAL)&&mc.player.getMainHandItem().hasFoil(),"Real synchronized rough opal uses native foil");check(!mc.player.getInventory().getItem(1).hasFoil(),"Excluded garnet keeps its original non-glint appearance");});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(4);shot(c,"2836-opal-inventory-foil-a");c.waitTicks(14);shot(c,"2836-opal-inventory-foil-b");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);
            server.accept(p->{p.getInventory().setItem(0,new ItemStack(ModItems.IRON_KNIFE));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.PRIMITIVE_SHIELD));p.inventoryMenu.broadcastChanges();});c.waitTicks(12);
            for(var dominant:new HumanoidArm[]{HumanoidArm.RIGHT,HumanoidArm.LEFT}){
                server.accept(p->{p.setMainArm(dominant);p.stopUsingItem();});c.runOnClient(mc->{mc.player.setMainArm(dominant);mc.options.setCameraType(CameraType.FIRST_PERSON);});c.getInput().lookAt(0,0);c.waitTicks(12);
                shot(c,"2836-shield-first-idle-dominant-"+dominant.name().toLowerCase(java.util.Locale.ROOT));
                c.getInput().holdMouse(3);c.waitTicks(8);c.runOnClient(mc->{check(mc.player.isUsingItem()&&mc.player.getUsedItemHand()==InteractionHand.OFF_HAND,"Real right mouse uses native offhand BLOCK");var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=(AvatarRenderState)renderer.createRenderState(mc.player,0);var pose=state.mainArm==HumanoidArm.RIGHT?state.leftArmPose:state.rightArmPose;check(pose==HumanoidModel.ArmPose.BLOCK,"Native arm pose is BLOCK");check(!(state.mainArm==HumanoidArm.RIGHT?state.leftHandItemState:state.rightHandItemState).isEmpty(),"Native item-in-hand layer retains the one actual shield");});
                shot(c,"2836-shield-first-block-dominant-"+dominant.name().toLowerCase(java.util.Locale.ROOT));c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(3);shot(c,"2836-shield-third-block-dominant-"+dominant.name().toLowerCase(java.util.Locale.ROOT));c.getInput().releaseMouse(3);c.waitTicks(6);shot(c,"2836-shield-third-idle-dominant-"+dominant.name().toLowerCase(java.util.Locale.ROOT));
            }
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));server.accept(p->{p.setMainArm(HumanoidArm.RIGHT);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));p.getInventory().setItem(0,new ItemStack(MetalWeapons.ITEMS.get("bronze_longsword")));p.inventoryMenu.broadcastChanges();});c.runOnClient(mc->mc.player.setMainArm(HumanoidArm.RIGHT));c.waitTicks(18);
            var target=new AtomicReference<java.util.UUID>();server.accept(p->{var n=EntityTypes.IRON_GOLEM.create(p.level(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(.5,301,2.5);p.level().addFreshEntity(n);target.set(n.getUUID());});c.waitTicks(5);aim(c,new Vec3(.5,302,2.5));c.getInput().holdMouse(1);c.waitTicks(1);c.getInput().releaseMouse(1);c.waitTicks(5);server.accept(p->{var n=(LivingEntity)p.level().getEntity(target.get());check(Math.abs(100-n.getHealth()-7)<.01,"Actual C2S charged bronze longsword hit deals7");n.discard();});shot(c,"2836-bronze-seven-damage-real-c2s");
            server.accept(p->{var sword=Sharpening.finish(new ItemStack(MetalWeapons.ITEMS.get("bronze_longsword")));sword.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("saved bronze"));sword.hurtAndBreak(9,p.level(),p,ignored->{});p.getInventory().setItem(0,sword);var opal=new ItemStack(Minerals.ROUGH_OPAL,7);opal.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("saved opal"));p.getInventory().setItem(1,opal);var shield=new ItemStack(ModItems.PRIMITIVE_SHIELD);shield.setDamageValue(9);p.setItemInHand(InteractionHand.OFF_HAND,shield);p.inventoryMenu.broadcastChanges();});c.waitTicks(6);c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(4);shot(c,"2836-final-armor-opal-shield-before-save");c.runOnClient(mc->mc.player.closeContainer());save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(12);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(p.getArmorValue()==18&&Math.abs(p.getAttributeValue(Attributes.ARMOR_TOUGHNESS)-6)<.001,"Actual player.dat reopening retains new native armor stats");check(CombatRules.damage(p.getMainHandItem())==8&&p.getMainHandItem().getDamageValue()==9&&Sharpening.remaining(p.getMainHandItem())==11&&p.getMainHandItem().getHoverName().getString().equals("saved bronze"),"Saved bronze7+1 preserves name, real wear and edge");check(p.getInventory().getItem(1).hasFoil()&&p.getInventory().getItem(1).getCount()==7&&p.getInventory().getItem(1).getHoverName().getString().equals("saved opal"),"Saved opal keeps native glint, count and custom name");check(p.getOffhandItem().getDamageValue()==9&&p.getOffhandItem().get(DataComponents.BLOCKS_ATTACKS).blockDelayTicks()==3,"One real offhand shield retains wear and three-tick blocking");});shot(c,"2836-actual-disk-reopen");
        }
        proof();PrimitiveSurvival.LOGGER.info("REVISION"+VISUAL_REVISION+"_CLIENT_OK opalNativeFoil=true shieldNativeBlockBothDominantArms=true actualBronzeC2SHit7=true actualPlayerDiskReopen=true");
    }
    private static void proof(){
        try{
            var result=new JsonObject();var classes=new JsonObject();
            for(String resource:new String[]{"dev/primitivesurvival/combat/CombatBalance.class","dev/primitivesurvival/client/FirstPersonJavelinPose.class"}){
                var url=Revision2836ClientTest.class.getClassLoader().getResource(resource);check(url!=null&&url.getProtocol().equals("file"),"Actual client class origin is inspectable");var base=java.nio.file.Path.of(url.toURI());for(int i=0;i<resource.split("/").length;i++)base=base.getParent();var root=base;
                try(var paths=java.nio.file.Files.walk(root)){for(var file:paths.filter(p->p.toString().endsWith(".class")).toList())classes.addProperty(root.relativize(file).toString().replace('\\','/'),sha(java.nio.file.Files.readAllBytes(file)));}
            }
            result.add("classes",classes);var resources=new JsonObject();for(String name:new String[]{"assets/primitive_survival/textures/item/rough_opal.png","assets/primitive_survival/items/primitive_shield.json","assets/primitive_survival/models/item/primitive_shield_in_hand.json","assets/primitive_survival/models/item/primitive_shield_blocking_in_hand.json"})try(var in=Revision2836ClientTest.class.getClassLoader().getResourceAsStream(name)){resources.addProperty(name,sha(in.readAllBytes()));}result.add("resources",resources);
            var root=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(root.resolve("AGENTS.md"))&&root.getParent()!=null)root=root.getParent();String mode=Boolean.getBoolean("primitive.graphicsEnhanced")?"iris":"native";java.nio.file.Files.writeString(root.resolve("reports/revision"+VISUAL_REVISION+"-client-"+mode+"-proof.json"),new GsonBuilder().setPrettyPrinting().create().toJson(result));
        }catch(Exception e){throw new RuntimeException(e);}
    }
    private static String sha(byte[] bytes)throws java.security.NoSuchAlgorithmException{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));}
}
