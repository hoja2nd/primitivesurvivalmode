package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.joml.Vector3f;

public final class GameMeat273ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Object field(Object o,String n){try{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new AssertionError(e);}}
    private static Vector3f v(JsonObject j,String key,float scale){var a=j.getAsJsonArray(key);return new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()).mul(scale);}
    private static void geometry(ClientGameTestContext c){c.runOnClient(mc->{try(var reader=mc.getResourceManager().getResourceOrThrow(net.minecraft.resources.Identifier.parse("minecraft:models/item/generated.json")).openAsReader()){
        var display=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("display");var resolver=new ItemModelResolver(mc.getModelManager());
        for(var item:List.of(ModItems.GAME_MEAT,ModItems.COOKED_GAME_MEAT))for(var context:List.of(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,ItemDisplayContext.FIRST_PERSON_LEFT_HAND,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,ItemDisplayContext.THIRD_PERSON_LEFT_HAND)){
            boolean left=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;boolean first=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;var base=display.getAsJsonObject((first?"firstperson":"thirdperson")+"_righthand");var old=new ItemTransform(v(base,"rotation",1),v(base,"translation",1F/16),v(base,"scale",1));var state=new ItemStackRenderState();resolver.updateForLiving(state,new ItemStack(item),context,mc.player);var actual=(ItemTransform)field(((Object[])field(state,"layers"))[0],"itemTransform");var a=new PoseStack();var b=new PoseStack();old.apply(left,a.last());actual.apply(left,b.last());var origin=new Vector3f(.5F,.5F,.5F);check(a.last().pose().transformPosition(origin,new Vector3f()).distance(b.last().pose().transformPosition(origin,new Vector3f()))<2e-6,"The native icon origin stays in the same grip");for(var axis:List.of(new Vector3f(1,0,0),new Vector3f(0,1,0)))check(a.last().pose().transformDirection(axis,new Vector3f()).add(b.last().pose().transformDirection(axis,new Vector3f())).length()<2e-6,"Icon X/Y directions are point-reflected in each actual baked hand context");check(a.last().pose().transformDirection(new Vector3f(0,0,1),new Vector3f()).distance(b.last().pose().transformDirection(new Vector3f(0,0,1),new Vector3f()))<2e-6&&actual.scale().equals(old.scale()),"Icon face normal and original size are retained");
        }
    }catch(Exception e){throw new AssertionError(e);}});}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Wild meat held origin reflection273");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);});c.getInput().lookAt(0,0);c.waitTicks(12);geometry(c);
            for(var item:List.of(ModItems.GAME_MEAT,ModItems.COOKED_GAME_MEAT))for(var hand:InteractionHand.values()){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getFoodData().setFoodLevel(5);p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(item,3));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);String name=item==ModItems.GAME_MEAT?"raw":"cooked";c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(4);c.takeScreenshot("meat-point-reflected-"+name+"-"+hand+"-firstperson");c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(4);c.takeScreenshot("meat-point-reflected-"+name+"-"+hand+"-thirdperson");c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.getInput().holdMouse(3);c.waitTicks(10);c.takeScreenshot("meat-point-reflected-"+name+"-"+hand+"-eating");c.getInput().releaseMouse(3);c.waitTicks(2);
            }
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);geometry(c);c.takeScreenshot("meat-point-reflection-after-resource-reload");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_GAME_MEAT273_OK nativeBakedContexts=8 pointReflectionXY=true normalAndOriginAndSizePreserved=true hands2=true perspectives2=true eating=true resourceReload=true");
    }
}
