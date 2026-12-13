package dev.primitivesurvival.test;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

/** Actual baked native transforms against the accepted pre-flip0.26.0 grip, not Euler-angle equality. */
public final class SwordGripClientTest implements FabricClientGameTest {
    private static final List<String> SWORDS=List.of("bronze_longsword","iron_longsword","meteoric_iron_longsword","meteoric_iron_longsword_etched");
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static ItemStack stack(String name){return name.endsWith("_etched")?MeteoricFinish.finish(new ItemStack(MetalWeapons.ITEMS.get("meteoric_iron_longsword"))):new ItemStack(MetalWeapons.ITEMS.get(name));}
    private static Object field(Object target,String name){try{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static Vector3f vector(JsonObject object,String key,float factor){var a=object.getAsJsonArray(key);return new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()).mul(factor);}
    private static void shaders(boolean enabled){try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");var config=api.getMethod("getConfig").invoke(api.getMethod("getInstance").invoke(null));config.getClass().getMethod("setShadersEnabledAndApply",boolean.class).invoke(config,enabled);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void geometry(ClientGameTestContext c){c.runOnClient(mc->{
        JsonObject baseline;
        try(var source=SwordGripClientTest.class.getResourceAsStream("/fixtures/sword-grip-0.26.0.json")){baseline=JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(source),StandardCharsets.UTF_8)).getAsJsonObject();}catch(java.io.IOException e){throw new AssertionError(e);}
        var resolver=new ItemModelResolver(mc.getModelManager());int count=0;
        for(var name:SWORDS)for(var context:List.of(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,ItemDisplayContext.FIRST_PERSON_LEFT_HAND,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,ItemDisplayContext.THIRD_PERSON_LEFT_HAND)){
            boolean left=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            String mode=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND?"firstperson":"thirdperson";
            var old=baseline.getAsJsonObject(name).getAsJsonObject(mode+(left?"_lefthand":"_righthand"));
            var accepted=new ItemTransform(vector(old,"rotation",1),vector(old,"translation",1F/16),vector(old,"scale",1));
            var state=new ItemStackRenderState();resolver.updateForLiving(state,stack(name),context,mc.player);
            var actual=(ItemTransform)field(((Object[])field(state,"layers"))[0],"itemTransform");
            var before=new PoseStack();var after=new PoseStack();accepted.apply(left,before.last());actual.apply(left,after.last());
            var grip=name.startsWith("meteoric")?new Vector3f(8.5F/32,5.5F/32,.5F):new Vector3f(6.5F/32,6.5F/32,.5F);
            var a=before.last().pose();var b=after.last().pose();String label=name+" "+context;
            check(a.transformPosition(grip,new Vector3f()).distance(b.transformPosition(grip,new Vector3f()))<2e-6,"Physical handle stays in the accepted hand: "+label);
            var axis=new Vector3f(1,1,0).normalize();check(a.transformDirection(axis,new Vector3f()).distance(b.transformDirection(axis,new Vector3f()))<2e-6,"Blade long direction is restored, never reversed: "+label);
            var normal=new Vector3f(0,0,1);check(a.transformDirection(normal,new Vector3f()).add(b.transformDirection(normal,new Vector3f())).length()<2e-6,"A true half-turn around the blade flips both blade faces: "+label);
            check(actual.scale().equals(accepted.scale()),"Approved sword size stays unchanged: "+label);count++;
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SWORD_GRIP_263_GEOMETRY actualBakedContexts={} originalGrip=true originalLongAxis=true axialHalfTurn=true scalePreserved=true",count);
    });}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));
        boolean iris=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Sword longitudinal grip0.26.3");ui.setAllowCommands(true);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.teleportTo(.5,301,.5);p.getInventory().clearContent();for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);suppressCommand(p,"time set noon");suppressCommand(p,"weather clear");});
            c.getInput().lookAt(0,0);c.waitTicks(15);geometry(c);
            for(boolean enabled:iris?new boolean[]{true,false}:new boolean[]{false}){
                if(iris)c.runOnClient(mc->shaders(enabled));c.waitTicks(14);
                for(var name:SWORDS)for(var hand:InteractionHand.values()){
                    server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,stack(name));p.inventoryMenu.broadcastChanges();});
                    c.runOnClient(mc->{mc.options.fov().set(70);mc.options.setCameraType(CameraType.FIRST_PERSON);});c.waitTicks(22);
                    c.takeScreenshot("sword-axial-first-"+name+"-"+hand+"-shaders-"+enabled);
                    c.runOnClient(mc->{mc.options.fov().set(35);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.waitTicks(7);
                    c.takeScreenshot("sword-axial-third-"+name+"-"+hand+"-shaders-"+enabled);ArmJointChecks.profile(c,"sword-axial-profile-"+name+"-"+hand+"-shaders-"+enabled);
                }
                server.accept(p->{p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.MAIN_HAND,stack("iron_longsword"));p.inventoryMenu.broadcastChanges();});
                c.runOnClient(mc->{mc.options.fov().set(70);mc.options.setCameraType(CameraType.FIRST_PERSON);});c.waitTicks(22);c.getInput().pressMouse(1);c.waitTicks(2);c.takeScreenshot("sword-native-first-swing-shaders-"+enabled);
                c.runOnClient(mc->{mc.options.fov().set(35);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.waitTicks(15);c.getInput().pressMouse(1);c.waitTicks(2);c.takeScreenshot("sword-native-third-swing-shaders-"+enabled);
            }
            c.runOnClient(mc->mc.reloadResourcePacks());c.waitTicks(30);geometry(c);
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SWORD_GRIP_263_OK iris={} allFourLooksBothHands=true nativeSwing=true actualResourceReload=true originalGripAndAxis=true",iris);
    }
    private static void suppressCommand(ServerPlayer p,String command){p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),command);}
}
