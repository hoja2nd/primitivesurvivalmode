package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class FoliagePolishClientTest implements FabricClientGameTest {
    public record Point(int x,int y){}
    public static final Map<String,Point> ICONS=new ConcurrentHashMap<>();
    public static int guiWidth,guiHeight;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void aim(ClientGameTestContext c,Vec3 point){float[] a=new float[2];c.runOnClient(mc->{var d=point.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    private static Object call(Object target,String name,Object... args){try{var cls=target instanceof Class<?> k?k:target.getClass();for(var method:cls.getMethods())if(method.getName().equals(name)&&method.getParameterCount()==args.length)return method.invoke(target instanceof Class<?>?null:target,args);throw new NoSuchMethodException(name);}catch(Exception error){throw new AssertionError(error);}}
    private static Object delayed(String name){try{return Class.forName("com.seibel.distanthorizons.api.DhApi$Delayed").getField(name).get(null);}catch(Exception error){throw new AssertionError(error);}}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Tree detail and compact effects0.10.3");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();
                for(int x=-12;x<=48;x++)for(int z=-12;z<=25;z++)for(int y=219;y<=220;y++)w.setBlock(new BlockPos(x,y,z),Blocks.DIRT.defaultBlockState(),2);
                int i=0;for(var sapling:List.of(HerbPlants.TEA,HerbPlants.COCA,HerbPlants.WILLOW_SAPLING)){var at=new BlockPos(i==0?0:i==1?12:28,221,0);w.setBlock(at,sapling.defaultBlockState().setValue(SaplingBlock.STAGE,1),3);((SaplingBlock)sapling).advanceTree(w,at,w.getBlockState(at),RandomSource.create(42+i));i++;}
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(16,231,32);p.getInventory().clearContent();int slot=0;for(var item:List.of(HerbPlants.TEA.asItem(),HerbTrees.TEA_LEAVES.asItem(),HerbPlants.COCA.asItem(),HerbTrees.COCA_LEAVES.asItem(),HerbPlants.WILLOW_SAPLING.asItem(),HerbPlants.WILLOW_LEAVES.asItem(),HerbTrees.TEA_LOG.asItem(),HerbTrees.COCA_LOG.asItem(),HerbPlants.WILLOW_LOG.asItem()))p.getInventory().setItem(slot++,new ItemStack(item));p.inventoryMenu.broadcastChanges();});
            c.waitTicks(12);aim(c,new Vec3(16,231,0));c.takeScreenshot("unchanged-tree-forms-refined-bark-leaves-and-distinct-sapling-icons");
            for(var hand:InteractionHand.values()){
                var at=new BlockPos(hand==InteractionHand.MAIN_HAND?0:3,221,8);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getAbilities().flying=false;p.onUpdateAbilities();p.setGameMode(GameType.SURVIVAL);p.teleportTo(at.getX()+.5,221,11.5);p.level().setBlock(at,HerbPlants.WILLOW_LOG.defaultBlockState(),3);p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);aim(c,Vec3.atCenterOf(at));c.getInput().pressMouse(3);c.waitTicks(4);
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.level().getBlockState(at).getValue(HerbPlants.BARK),"Actual empty-hand right click leaves willow bark intact");p.setItemInHand(hand,new ItemStack(hand==InteractionHand.MAIN_HAND?ModItems.STONE_AXE:Items.IRON_AXE));p.inventoryMenu.broadcastChanges();});c.waitTicks(4);c.getInput().pressMouse(3);world.getServer().waitFor(server->!world.getConnection().getServerPlayer().level().getBlockState(at).getValue(HerbPlants.BARK));
                world.getServer().runOnServer(server->check(world.getConnection().getServerPlayer().getItemInHand(hand).getDamageValue()==1,"Actual main/offhand axe right click strips with native wear"));c.takeScreenshot("willow-stripped-by-axe-only-"+hand);
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var drink=new ItemStack(BrewingItems.ULTIMATE);drink.set(ModComponents.HERBAL_DOSE,BrewingData.dose(List.of("chili","tea","coca","ginseng","willow","reishi")));p.getInventory().setItem(0,drink);p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,new Vec3(3,224,18));c.getInput().holdMouse(3);c.waitTicks(36);c.getInput().releaseMouse(3);c.waitFor(mc->ICONS.size()==6);
            c.runOnClient(mc->{check(ICONS.values().stream().allMatch(p->p.y()==guiHeight-53&&p.x()>=guiWidth/2+8&&p.x()+12<=guiWidth/2+91),"All six real effects render above hunger, clear of the top-right minimap");});c.takeScreenshot("six-ultimate-effects-small-icons-above-hunger-minimap-unobstructed");
            world.getServer().runOnServer(server->world.getConnection().getServerPlayer().addEffect(new MobEffectInstance(MobEffects.POISON,600)));c.waitFor(mc->ICONS.size()==7);c.runOnClient(mc->check(ICONS.values().stream().map(Point::y).distinct().count()==2,"Additional harmful effects wrap to a second compact row"));c.takeScreenshot("seven-effects-wrap-without-covering-food-or-minimap");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var w=p.level();for(int x=39;x<=42;x++)for(int z=7;z<=10;z++)for(int y=221;y<=225;y++)w.setBlock(new BlockPos(x,y,z),Blocks.WATER.defaultBlockState(),3);p.teleportTo(40.5,222,8.5);p.setAirSupply(100);});c.waitFor(mc->mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER));c.waitTicks(6);c.runOnClient(mc->check(ICONS.values().stream().mapToInt(Point::y).max().orElseThrow()==guiHeight-73,"Underwater effects move above the native air bubbles"));c.takeScreenshot("compact-effects-clear-underwater-air-bubbles");
            if(FabricLoader.getInstance().isModLoaded("iris")){
                c.runOnClient(mc->{try{check((boolean)call(call(Class.forName("net.irisshaders.iris.api.v0.IrisApi"),"getInstance"),"isShaderPackInUse"),"Complementary is actively rendering");check(!((boolean)call(Class.forName("net.irisshaders.iris.Iris"),"isFallback")),"Iris is not using its fallback renderer");check(call(delayed("renderProxy"),"getRenderingEngine")!=null,"Distant Horizons has an actual rendering engine");var depth=call(delayed("renderProxy"),"getDhDepthTextureGlId");check((boolean)depth.getClass().getField("success").get(depth)&&((Number)depth.getClass().getField("payload").get(depth)).intValue()>0,"Distant Horizons rendered a real depth texture with the shader");var recovery=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(mc.gameDirectory.toPath().resolve("config/primitive-graphics-recovery.json"))).getAsJsonObject();check(recovery.get("status").getAsString().equals("ready")&&recovery.get("renderedWorld").getAsBoolean(),"A real rendered client clears startup recovery before exit");}catch(Exception error){throw new AssertionError(error);}});
            }
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_FOLIAGE_POLISH_CLIENT_OK trees=true distinctIcons=true mainOffhandAxeOnly=true effects6=foodAbove effects7=twoRows water=airClear shaderAndLod={}",FabricLoader.getInstance().isModLoaded("iris"));
        }
    }
}
