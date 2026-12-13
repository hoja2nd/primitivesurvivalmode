package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.painting.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;

public final class Palette2858ClientTest implements FabricClientGameTest {
    static final BlockPos AT=new BlockPos(3,221,1),POT=new BlockPos(-2,221,1);
    static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    static ItemStack palette(List<ItemStack> paints){var s=new ItemStack(PaintBoxes.ITEM);s.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(paints));return s;}
    static List<Integer> colours(PaintBoxes.Entity box){return java.util.stream.IntStream.range(0,9).mapToObj(i->{var p=Paints.colour(box.getItem(i));return p==null?-1:p.rgb();}).toList();}
    static List<ItemStack> full(){return Paints.basic().subList(0,9);}
    static List<ItemStack> mixed(){var a=new ArrayList<>(full());a.set(0,Paints.stack(PaintColour.base(0)));a.set(4,Paints.stack(PaintColour.mix(List.of(PaintColour.base(0x994936),PaintColour.base(0x244ab3)))));return a;}
    static List<ItemStack> sparse(){var a=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));for(int i:new int[]{0,4,8})a.set(i,full().get(i));return a;}
    static final class Probe extends Screen {
        final String scenario,mode;final List<ItemStack> paints;final ItemStack current,clay,broken;
        Probe(String scenario,String mode,List<ItemStack> paints){super(Component.literal("Palette pixel regression2858"));this.scenario=scenario;this.mode=mode;this.paints=paints;current=palette(paints);clay=current.copy();clay.set(DataComponents.ITEM_MODEL,Identifier.parse("primitive_survival_test:palette_clay_reference"));broken=current.copy();broken.set(DataComponents.ITEM_MODEL,Identifier.parse("primitive_survival_test:palette_broken_reference"));}
        @Override public boolean isPauseScreen(){return false;}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
            g.fill(0,0,width,height,0xff596976);g.text(font,scenario+" / "+mode,12,8,0xffffffff,false);
            var items=List.of(current,clay,broken);var labels=List.of("Fixed", "Original clay", "Previous bug");
            for(int i=0;i<3;i++){int x=12+i*140;g.text(font,labels.get(i),x,28,0xffffffff,false);g.pose().pushMatrix();g.pose().translate(x,42);g.pose().scale(7,7);g.item(items.get(i),0,0);g.pose().popMatrix();}
            for(int i=0;i<9;i++){var paint=i<paints.size()&&!paints.get(i).isEmpty()?paints.get(i):full().get(i);int rgb=Paints.colour(paint).rgb(),x=12+i*22;g.fill(x,182,x+16,198,0xff000000|rgb);g.item(paint,x,205);}
        }
        void record(){try{var j=new com.google.gson.JsonObject();j.addProperty("width",width);j.addProperty("height",height);j.addProperty("iconScale",7);j.addProperty("iconY",42);var slots=new com.google.gson.JsonArray();for(int i=0;i<9;i++){var p=i<paints.size()?Paints.colour(paints.get(i)):null;slots.add(p==null?-1:p.rgb());}j.add("slots",slots);var root=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(root.resolve("AGENTS.md")))root=root.getParent();java.nio.file.Files.writeString(root.resolve("reports/revision2858-probe-"+mode+"-"+scenario+".json"),j.toString());}catch(Exception e){throw new RuntimeException(e);}}
    }
    static void probe(ClientGameTestContext c,String mode,String scenario,List<ItemStack> paints){c.setScreen(()->new Probe(scenario,mode,paints));c.waitTicks(4);c.runOnClient(mc->((Probe)mc.gui.screen()).record());c.takeScreenshot("2858-"+mode+"-probe-"+scenario);c.runOnClient(mc->mc.gui.setScreen(null));}
    static void shader(ClientGameTestContext c,String name){c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.Iris");var config=api.getMethod("getIrisConfig").invoke(null);config.getClass().getMethod("setShaderPackName",String.class).invoke(config,name);config.getClass().getMethod("save").invoke(config);api.getMethod("reload").invoke(null);}catch(Exception e){throw new RuntimeException(e);}});Trough2854ClientTest.shader(c,name);}
    @Override public void runTest(ClientGameTestContext c){
        boolean iris=FabricLoader.getInstance().isModLoaded("iris");String mode=iris?"iris":"native";TestWorldSave save;var expected=new AtomicReference<List<Integer>>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Palette2858 actual pixels and placed sync");ui.setSeed("2858");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));server.accept(Paint2856ClientTest::setup);world.getConnection().waitForChunksRender();
            probe(c,mode,"empty",List.of());probe(c,mode,"sparse",sparse());probe(c,mode,"full",full());probe(c,mode,"black-mixed",mixed());
            server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,palette(mixed()));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().is(PaintBoxes.ITEM));Revision2838ClientTest.aim(c,new Vec3(3.5,221,1.5));c.getInput().pressMouse(3);c.waitFor(mc->mc.level.getBlockEntity(AT) instanceof PaintBoxes.Entity b&&Paints.colour(b.getItem(0))!=null);world.getServer().waitFor(sv->world.getConnection().getServerPlayer().level().getBlockEntity(AT) instanceof PaintBoxes.Entity b&&Paints.colour(b.getItem(0))!=null);
            c.runOnClient(mc->{var b=(PaintBoxes.Entity)mc.level.getBlockEntity(AT);check(colours(b).equals(mixed().stream().map(p->Paints.colour(p).rgb()).toList()),"Fresh placement syncs every real colour without opening its inventory");mc.options.fov().set(35);});server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(3.5,222.5,1.5);});c.waitFor(mc->mc.player.position().distanceToSqr(new Vec3(3.5,222.5,1.5))<.01);world.getConnection().waitForChunksRender();Revision2838ClientTest.aim(c,new Vec3(3.5,221.13,1.5));c.waitTicks(8);c.takeScreenshot("2858-"+mode+"-placed-nine-colours-including-real-black-and-mixture");
            server.accept(p->{var b=(PaintBoxes.Entity)p.level().getBlockEntity(AT);b.setItem(0,ItemStack.EMPTY);b.setItem(8,Paints.basic().get(1));});c.waitFor(mc->mc.level.getBlockEntity(AT) instanceof PaintBoxes.Entity b&&b.getItem(0).isEmpty()&&Paints.colour(b.getItem(8)).rgb()==0xb88a43);c.takeScreenshot("2858-"+mode+"-placed-empty-well-and-updated-colour-with-menu-closed");
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getAbilities().flying=false;p.onUpdateAbilities();p.teleportTo(.5,221,.5);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.level().setBlock(POT,Blocks.DECORATED_POT.defaultBlockState(),3);var pot=(Container)p.level().getBlockEntity(POT);pot.setItem(0,new ItemStack(Items.APPLE,17));pot.setItem(26,new ItemStack(Items.STONE,64));p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.getMainHandItem().isEmpty()&&mc.level.getBlockState(POT).is(Blocks.DECORATED_POT)&&mc.player.position().distanceToSqr(new Vec3(.5,221,.5))<.01);Revision2838ClientTest.aim(c,Vec3.atCenterOf(POT));c.getInput().holdMouse(1);c.waitTicks(5);server.accept(p->check(p.level().getBlockState(POT).is(Blocks.DECORATED_POT),"Large pot survives the initial five actual barehand mining ticks"));c.takeScreenshot("2858-"+mode+"-large-pot-needs-sustained-mining");c.waitFor(mc->mc.level.getBlockState(POT).isAir(),80);c.getInput().releaseMouse(1);world.getServer().waitFor(sv->world.getConnection().getServerPlayer().level().getBlockState(POT).isAir());server.accept(p->{var drops=p.level().getEntitiesOfClass(ItemEntity.class,new AABB(POT).inflate(2));int apples=p.getInventory().countItem(Items.APPLE),stone=p.getInventory().countItem(Items.STONE);for(var e:drops){var stack=e.getItem();if(stack.is(Items.APPLE))apples+=stack.getCount();if(stack.is(Items.STONE))stone+=stack.getCount();for(var item:stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList()){if(item.is(Items.APPLE))apples+=item.getCount();if(item.is(Items.STONE))stone+=item.getCount();}}check(apples==17&&stone==64,"Longer native mining preserves every stored item, with no duplication: apples="+apples+" stone="+stone+" drops="+drops.stream().map(e->e.getItem()+" content="+e.getItem().getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList()).toList());var b=(PaintBoxes.Entity)p.level().getBlockEntity(AT);expected.set(colours(b));});
            if(iris){shader(c,Trough2854ClientTest.BLISS);probe(c,"bliss","empty",List.of());probe(c,"bliss","full",full());server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(3.5,222.5,1.5);});c.waitFor(mc->mc.player.position().distanceToSqr(new Vec3(3.5,222.5,1.5))<.01);world.getConnection().waitForChunksRender();Revision2838ClientTest.aim(c,new Vec3(3.5,221.13,1.5));c.waitTicks(8);c.takeScreenshot("2858-bliss-placed-colours");}
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();c.waitFor(mc->mc.level.getBlockEntity(AT) instanceof PaintBoxes.Entity b&&colours(b).equals(expected.get()));c.takeScreenshot("2858-"+mode+"-real-reopen-retains-placed-colour-sync");}
        Revision2858Proof.write(mode);PrimitiveSurvival.LOGGER.info("PALETTE2858_CLIENT_OK mode={} freshPlacedSync=true liveEditSync=true realBlack=true mixedColour=true largePotDelayedAndContentsExact=true diskReopen=true",mode);
    }
}
