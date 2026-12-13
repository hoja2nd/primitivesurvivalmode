package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.painting.*;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.records.ClayTablets;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class Paint2856ClientTest implements FabricClientGameTest {
    static final BlockPos WALL=new BlockPos(0,222,3),PALETTE=new BlockPos(3,221,1),HEARTH=new BlockPos(-3,221,1);
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static void close(ClientGameTestContext c){c.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);c.waitTicks(4);}
    static void mouse(ClientGameTestContext c,double x,double y){double scale=c.computeOnClient(mc->mc.getWindow().getGuiScale());c.getInput().setCursorPos(x*scale,y*scale);}
    static int[] canvas(ClientGameTestContext c){return c.computeOnClient(mc->{var s=(PaintingScreen)mc.gui.screen();int cell=Math.max(4,Math.min(14,(s.height-112)/16));return new int[]{(s.width-cell*16)/2,34,cell};});}
    static void clickPaint(ClientGameTestContext c,int index){var xy=canvas(c);mouse(c,xy[0]+index*20+8,xy[1]+xy[2]*16+18);c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);c.waitTicks(2);}
    static void stroke(ClientGameTestContext c,int from,int to){var a=canvas(c);mouse(c,a[0]+(from%16+.5)*a[2],a[1]+(from/16+.5)*a[2]);c.getInput().holdMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);c.waitTick();mouse(c,a[0]+(to%16+.5)*a[2],a[1]+(to/16+.5)*a[2]);c.waitTicks(3);c.getInput().releaseMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);c.waitTicks(4);}
    static void setup(ServerPlayer p){
        p.setGameMode(GameType.SURVIVAL);p.removeAllEffects();PlayerAppearance.accept(p,AppearanceProfile.DEFAULT);
        for(int x=-7;x<=7;x++)for(int z=-4;z<=8;z++){p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int y=221;y<226;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}
        p.teleportTo(.5,221,.5);p.level().setBlock(WALL,Blocks.OAK_PLANKS.defaultBlockState(),3);p.getInventory().clearContent();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Painting.BRUSH));
        var box=new ItemStack(PaintBoxes.ITEM);PaintBoxes.contents(box,List.of(Paints.basic().get(2),Paints.basic().get(3),Paints.basic().get(4)));p.getInventory().setItem(1,box);p.inventoryMenu.broadcastChanges();
    }
    static void water(ServerPlayer p){
        p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"weather clear");
        for(int x=-1;x<=64;x++)for(int z=31;z<=96;z++){
            p.level().setBlock(new BlockPos(x,56,z),Blocks.SAND.defaultBlockState(),2);
            for(int y=57;y<=63;y++)p.level().setBlock(new BlockPos(x,y,z),(x==-1||x==64||z==31||z==96?Blocks.STONE:Blocks.WATER).defaultBlockState(),2);
            for(int y=64;y<=88;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
        }
        p.level().setBlock(new BlockPos(24,65,72),Blocks.STONE.defaultBlockState(),3);p.level().setBlock(new BlockPos(24,66,72),Blocks.WATER.defaultBlockState(),3);
    }
    static void waterViews(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,Runnable ready,String prefix){
        server.accept(Paint2856ClientTest::water);server.accept(p->p.teleportTo(24.5,83,42.5));ready.run();c.waitTicks(50);Revision2838ClientTest.aim(c,new Vec3(24.5,63.5,72.5));c.waitTicks(10);c.takeScreenshot("2856-"+prefix+"-flowing-water-one-chunk-high-camera");
        server.accept(p->p.teleportTo(24.5,64.2,42.5));c.waitFor(mc->Math.abs(mc.player.getY()-64.2)<.1);ready.run();Revision2838ClientTest.aim(c,new Vec3(24.5,63.5,72.5));c.waitTicks(15);c.takeScreenshot("2856-"+prefix+"-flowing-water-low-camera");
        server.accept(p->{for(int x=23;x<=25;x++)for(int z=40;z<=42;z++)p.level().setBlock(new BlockPos(x,83,z),Blocks.STONE.defaultBlockState(),3);p.teleportTo(24.5,84,41.5);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.LEATHER_CHESTPLATE));p.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.LEATHER_LEGGINGS));p.setItemInHand(InteractionHand.OFF_HAND,Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),LightingClock.now()),LightingClock.now()));});
        c.waitFor(mc->Math.abs(mc.player.getY()-84)<.1);ready.run();c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.getInput().lookAt(0,0);c.waitTicks(30);c.takeScreenshot("2856-"+prefix+"-night-third-person-skin-head-and-lantern");c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
    }
    static void horseEscape(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        var horses=new ArrayList<net.minecraft.world.entity.animal.equine.Horse>();var starts=new ArrayList<Vec3>();var max=new double[3];double[] base={.1125,.22,.3375};
        server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,221,5.5);for(int x=-12;x<=12;x++)for(int z=8;z<=90;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);for(int i=0;i<3;i++){var horse=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);horse.setPos(-8+i*8+.5,221,14.5);horse.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(base[i]);horse.getRandom().setSeed(2856);p.level().addFreshEntity(horse);horse.setLastHurtByMob(p);horses.add(horse);starts.add(horse.position());}});
        c.waitTicks(20);for(int tick=0;tick<12;tick++){c.waitTicks(5);server.accept(p->{for(int i=0;i<3;i++)max[i]=Math.max(max[i],horses.get(i).getSpeed());});}
        server.accept(p->{double expected=dev.primitivesurvival.entities.EquineFlee.pace(horses.getFirst());for(int i=0;i<3;i++){var horse=horses.get(i);check(horse.position().distanceTo(starts.get(i))>6&&max[i]>expected*.9&&max[i]<=expected+.0001,"Slow/average/fast horses physically escape at the uniform deer pace: base="+base[i]+" max="+max[i]);check(Math.abs(horse.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getBaseValue()-base[i])<1e-6,"Ridden base speed remains unchanged: expected="+base[i]+" actual="+horse.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getBaseValue()+" effective="+horse.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));horse.discard();}PrimitiveSurvival.LOGGER.info("PAINT2856_HORSES actualNativeFlee=true maxima={} deerPace={}",java.util.Arrays.toString(max),expected);});
    }
    static void submergedSmoke(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        server.accept(p->{var cigar=dev.primitivesurvival.tobacco.Tobacco.ignite(new ItemStack(dev.primitivesurvival.tobacco.Tobacco.CIGAR));cigar.set(dev.primitivesurvival.tobacco.Tobacco.FUEL,new dev.primitivesurvival.tobacco.PipeFuel(7000,true,dev.primitivesurvival.tobacco.Tobacco.now()));p.setItemInHand(InteractionHand.MAIN_HAND,cigar);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->dev.primitivesurvival.tobacco.Tobacco.lit(mc.player.getMainHandItem()));c.getInput().holdMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);try{c.waitFor(mc->mc.player.isUsingItem());server.accept(p->p.teleportTo(4.5,60,48.5));c.waitFor(mc->mc.player.isUnderWater()&&!dev.primitivesurvival.tobacco.Tobacco.lit(mc.player.getMainHandItem())&&!mc.player.isUsingItem());server.accept(p->{var held=p.getMainHandItem();check(dev.primitivesurvival.tobacco.Tobacco.fuel(held).units()>0&&dev.primitivesurvival.tobacco.Tobacco.light(held)==0,"Real underwater inhalation stops and retains the unburnt cigar");check(!p.hasEffect(dev.primitivesurvival.tobacco.Tobacco.EFFECT),"Submersion cannot complete an inhalation or emit an effect");});c.takeScreenshot("2856-real-submerged-cigar-retains-length-without-embers");}finally{c.getInput().releaseMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);}
    }
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=FabricLoader.getInstance().isModLoaded("iris"),baseline=Boolean.getBoolean("primitive.dhWaterBaseline");String mode=iris?(baseline?"dh334-baseline":"dh333"):"native";TestWorldSave save;var placed=new AtomicReference<ItemStack>();
        c.runOnClient(mc->mc.options.fov().set(55));
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Paint palette and shader water2856");ui.setSeed("2856");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(Paint2856ClientTest::setup);world.getConnection().waitForChunksRender();
            if(!baseline){
                Bread2852ClientTest.inventory(c);server.accept(p->{p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.getCraftSlots().setItem(1,new ItemStack(ModItems.ANIMAL_FAT));p.inventoryMenu.getCraftSlots().setItem(7,new ItemStack(Items.LAPIS_LAZULI));HandCrafting.refresh(p);});c.waitFor(mc->Paints.colour(mc.player.inventoryMenu.getSlot(0).getItem())!=null);Bread2852ClientTest.hover(c,0);c.takeScreenshot("2856-"+mode+"-actual-blue-paint-preview");Revision2838ClientTest.output(c);server.accept(p->check(Paints.colour(p.inventoryMenu.getCarried())!=null||p.getInventory().getNonEquipmentItems().stream().anyMatch(s->Paints.colour(s)!=null),"Actual native output click crafts painted component"));close(c);
                server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Painting.BRUSH));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(Painting.BRUSH));Revision2838ClientTest.aim(c,Vec3.atCenterOf(WALL));c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);c.waitFor(mc->mc.gui.screen() instanceof PaintingScreen&&!PaintingClient.PALETTE.isEmpty());clickPaint(c,1);stroke(c,0,255);c.takeScreenshot("2856-"+mode+"-actual-continuous-diagonal-paint-ui");
                server.accept(p->{var face=Painting.face(p.level(),WALL,Direction.NORTH);check(java.util.stream.IntStream.range(0,16).allMatch(n->face.pixels().get(n*17)==0x244ab3),"One fast native drag paints every diagonal pixel");check(PaintBoxes.contents(p.getInventory().getItem(1)).stream().map(Paints::colour).filter(a->a.rgb()==0x244ab3).findFirst().orElseThrow().remaining()==48,"Server spends exactly16 pigment uses");});clickPaint(c,0);stroke(c,0,0);close(c);c.waitTicks(5);c.takeScreenshot("2856-"+mode+"-world-pigment-overlay-original-wood-erased-corner");
                server.accept(p->{var cow=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);cow.setPos(2,221,1);var body=Carcasses.create(p.level(),cow);p.getInventory().setItem(2,new ItemStack(ModItems.STONE_KNIFE));p.openMenu(new SimpleMenuProvider((id,inventory,owner)->new CarcassMenu(id,inventory,body),net.minecraft.network.chat.Component.translatable("primitive.carcass.animal")));});c.waitFor(mc->mc.gui.screen() instanceof CarcassScreen);c.takeScreenshot("2856-"+mode+"-animal-carcass-native-inventory-no-timer-fat");close(c);
                server.accept(p->p.level().getEntitiesOfClass(CarcassEntity.class,new AABB(-5,220,-4,6,226,6)).forEach(CarcassEntity::discard));
                server.accept(p->{p.level().setBlock(HEARTH,Facilities.BLOCKS[Facilities.SMALL].defaultBlockState(),3);var be=(FacilityBlockEntity)p.level().getBlockEntity(HEARTH);be.selected="primitive_survival:painting/fire_paint_palette_small_hearth";be.setItem(4,new ItemStack(PaintBoxes.UNFIRED));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,2));p.openMenu(be);});c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);c.takeScreenshot("2856-"+mode+"-unfired-palette-small-hearth");world.getServer().waitFor(s->((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(HEARTH)).getItem(9).is(PaintBoxes.ITEM));c.takeScreenshot("2856-"+mode+"-fired-palette-small-hearth-output");close(c);
                server.accept(p->{var box=p.getInventory().removeItemNoUpdate(1);placed.set(box.copy());p.setItemInHand(InteractionHand.MAIN_HAND,box);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(PaintBoxes.ITEM));PrimitiveSurvival.LOGGER.info("PAINT2856_PLACE nativeHeldReady=true");Revision2838ClientTest.aim(c,new Vec3(3.5,221,1.5));c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);c.waitFor(mc->mc.level.getBlockState(PALETTE).is(PaintBoxes.BLOCK));PrimitiveSurvival.LOGGER.info("PAINT2856_PLACE nativePlaced=true");c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);c.waitFor(mc->mc.gui.screen() instanceof PaintBoxScreen);Bread2852ClientTest.hover(c,0);c.takeScreenshot("2856-"+mode+"-installed-nine-colour-palette-remaining-uses");close(c);
                server.accept(p->{check(p.gameMode.destroyBlock(PALETTE),"Real survival palette destruction succeeds");var drops=p.level().getEntitiesOfClass(ItemEntity.class,new AABB(PALETTE).inflate(2));check(drops.size()==1&&ItemStack.matches(drops.getFirst().getItem(),placed.get()),"Real destruction drops one palette and preserves its exact colour components: actual="+drops.stream().map(ItemEntity::getItem).toList()+" expected="+placed.get());var recovered=drops.getFirst().getItem().copy();drops.getFirst().discard();p.setItemInHand(InteractionHand.MAIN_HAND,recovered);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(PaintBoxes.ITEM)&&mc.level.getBlockState(PALETTE).isAir());c.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);c.waitFor(mc->mc.level.getBlockState(PALETTE).is(PaintBoxes.BLOCK));world.getServer().waitFor(sv->world.getConnection().getServerPlayer().level().getBlockEntity(PALETTE) instanceof PaintBoxes.Entity);

            }
            if(!baseline)horseEscape(c,server);
            if(iris){c.runOnClient(mc->{try{var irisClass=Class.forName("net.irisshaders.iris.Iris");var config=irisClass.getMethod("getIrisConfig").invoke(null);config.getClass().getMethod("setShaderPackName",String.class).invoke(config,Trough2854ClientTest.BLISS);config.getClass().getMethod("setShadersEnabled",boolean.class).invoke(config,true);config.getClass().getMethod("save").invoke(config);irisClass.getMethod("reload").invoke(null);}catch(Exception e){throw new RuntimeException(e);}});world.getConnection().waitForChunksRender();Trough2854ClientTest.shader(c,Trough2854ClientTest.BLISS);}
            waterViews(c,server,world.getConnection()::waitForChunksRender,mode);if(!baseline)submergedSmoke(c,server);
            if(iris&&!baseline){server.accept(p->{p.teleportTo(.5,221,.5);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Painting.BRUSH));});c.waitFor(mc->mc.player.position().distanceToSqr(new Vec3(.5,221,.5))<.01);world.getConnection().waitForChunksRender();Revision2838ClientTest.aim(c,Vec3.atCenterOf(WALL));c.waitFor(mc->!mc.player.isUnderWater()&&PaintingClient.FACES.containsKey(new PaintingClient.Key(WALL,Direction.NORTH)));c.waitTicks(15);c.takeScreenshot("2856-bliss-world-paint-layer-original-wood-and-erased-pixel");}
            server.accept(p->p.inventoryMenu.broadcastChanges());
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();if(!baseline)world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(Painting.face(p.level(),WALL,Direction.NORTH).pixels().get(17)==0x244ab3&&Painting.face(p.level(),WALL,Direction.NORTH).pixels().get(0)==-1,"Paint and erased original surface survive actual disk reopen");var be=(PaintBoxes.Entity)p.level().getBlockEntity(PALETTE);var result=new ItemStack(PaintBoxes.ITEM);result.applyComponents(be.collectComponents());check(ItemStack.matches(result,placed.get()),"Palette colours and remaining uses survive actual disk reopen");});if(iris&&!baseline)c.waitFor(mc->PaintingClient.FACES.containsKey(new PaintingClient.Key(WALL,Direction.NORTH)));c.takeScreenshot("2856-"+mode+"-real-disk-reopen");}
        Revision2856Proof.write(mode);PrimitiveSurvival.LOGGER.info(baseline?"PAINT2856_BASELINE_OK mode={} waterHighLow=true thirdPersonNight=true":"PAINT2856_CLIENT_OK mode={} realInput=true consumed16=true erasedOriginal=true persistentPalette=true waterHighLow=true thirdPersonNight=true",mode);
    }
}
