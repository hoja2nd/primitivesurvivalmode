package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tobacco.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.client.DynamicTorchLights;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
public final class Pipe2819ClientTest implements FabricClientGameTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static Object field(Object o,String n)throws ReflectiveOperationException{var f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}
    static int baked(Minecraft mc,InteractionHand hand,boolean first){
        var ctx=hand==InteractionHand.MAIN_HAND?(first?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND):(first?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_LEFT_HAND);var state=new ItemStackRenderState();new ItemModelResolver(mc.getModelManager()).updateForTopItem(state,mc.player.getItemInHand(hand),ctx,mc.level,mc.player,0);
        try{var layers=(Object[])field(state,"layers");var quads=(ItemQuads)field(layers[0],"quads");return quads.all().stream().mapToInt(q->q.materialInfo().lightEmission()).max().orElse(0);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static int nearbyLight(Minecraft mc){int max=0;var at=mc.player.blockPosition().above();for(var p:BlockPos.betweenClosed(at.offset(-2,-2,-2),at.offset(2,2,2)))max=Math.max(max,DynamicTorchLights.emissionAt(p.asLong()));return max;}
    @Override public void runTest(ClientGameTestContext c){
        if(!Boolean.getBoolean("primitive.pipeOnly"))new Tobacco2817ClientTest().runTest(c);TestWorldSave save;double[] distance=new double[2];var start=new AtomicReference<Vec3>();var stored=new AtomicInteger();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Full-speed pipe walking and hollow ember bowl2819");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();java.util.function.Consumer<java.util.function.Consumer<net.minecraft.server.level.ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();for(var q:BlockPos.betweenClosed(new BlockPos(-6,300,-6),new BlockPos(26,300,85)))p.level().setBlock(q,Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);p.setSprinting(false);p.removeEffect(Tobacco.EFFECT);var pipe=new ItemStack(Tobacco.PIPE);pipe.set(DataComponents.CUSTOM_NAME,Component.literal("Owned pipe2819"));p.setItemInHand(InteractionHand.MAIN_HAND,pipe);p.getInventory().setItem(20,new ItemStack(Tobacco.POWDER,3));p.inventoryMenu.broadcastChanges();});c.waitTicks(10);c.getInput().lookAt(0,0);c.takeScreenshot("2819-empty-pipe-open-mouthpiece");c.getInput().pressMouse(3);c.waitTicks(7);server.accept(p->check(Tobacco.fuel(p.getMainHandItem()).units()==12000&&p.getInventory().getItem(20).getCount()==2&&p.getOffhandItem().isEmpty()&&!Tobacco.lit(p.getMainHandItem()),"Actual C2S fills from inventory with the other hand empty, spending one powder without lighting"));c.takeScreenshot("2819-owned-powder-fills-visible-tobacco-leaves");
            c.runOnClient(mc->{var s=mc.player.getMainHandItem();var tips=s.getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL);check(tips.size()==2&&tips.get(1).getString().contains("100%"),"Actual native tooltip contains only name and remaining tobacco");});c.setScreen(()->new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player));c.waitTicks(4);c.takeScreenshot("2819-pipe-inventory-filled-icon");c.runOnClient(mc->mc.player.closeContainer());
            server.accept(p->{p.getInventory().setItem(21,new ItemStack(ModItems.EMBER));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.getInput().pressMouse(3);c.waitTicks(6);server.accept(p->{check(Tobacco.lit(p.getMainHandItem()),"Actual second click ignites from the owned source");start.set(p.position());});c.getInput().holdKey(o->o.keyUp);c.waitTicks(40);server.accept(p->distance[0]=p.position().distanceTo(start.get()));c.getInput().releaseKey(o->o.keyUp);c.waitTicks(5);
            server.accept(p->{p.teleportTo(.5,301,.5);p.setDeltaMovement(Vec3.ZERO);p.setSprinting(false);p.removeEffect(Tobacco.EFFECT);});c.waitTicks(8);c.runOnClient(mc->mc.player.setDeltaMovement(Vec3.ZERO));server.accept(p->start.set(p.position()));c.getInput().holdMouse(3);c.waitTicks(3);c.getInput().holdKey(o->o.keyUp);c.waitTicks(12);c.getInput().pressKey(o->o.keySprint);c.waitTicks(28);server.accept(p->{distance[1]=p.position().distanceTo(start.get());check(p.isUsingItem()&&!p.isSprinting()&&Math.abs(distance[1]/distance[0]-1)<.06,"Actual inhaling walk matches baseline while native sprint input is rejected: "+Arrays.toString(distance));});c.takeScreenshot("2819-normal-speed-walking-while-inhaling");c.getInput().releaseKey(o->o.keyUp);c.getInput().releaseMouse(3);c.waitTicks(8);
            Smoking2821ClientCases.run(c,server);Trough2821ClientCases.run(c,server);Equine2821ClientCases.run(c,server);Pipe2820ClientCases.run(c,server);
            server.accept(p->{for(var q:BlockPos.betweenClosed(new BlockPos(8,300,-8),new BlockPos(24,307,8)))if(q.getX()==8||q.getX()==24||q.getZ()==-8||q.getZ()==8||q.getY()==300||q.getY()==307)p.level().setBlock(q,Blocks.STONE.defaultBlockState(),2);p.teleportTo(16.5,301,.5);p.setDeltaMovement(Vec3.ZERO);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.removeEffect(Tobacco.EFFECT);p.inventoryMenu.broadcastChanges();});c.waitTicks(10);
            for(var hand:InteractionHand.values()){
                server.accept(p->{p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.setItemInHand(hand,new ItemStack(Tobacco.PIPE));MaterialPouch.get(p).setItem(24,new ItemStack(Tobacco.POWDER,2));p.inventoryMenu.broadcastChanges();});c.waitTicks(6);c.getInput().pressMouse(3);c.waitTicks(8);server.accept(p->{check(Tobacco.fuel(p.getItemInHand(hand)).units()==12000&&MaterialPouch.get(p).getItem(24).getCount()==1,"Actual C2S fills either hand from owned pouch powder");p.getInventory().setItem(21,new ItemStack(ModItems.EMBER));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.getInput().pressMouse(3);c.waitTicks(10);
                int[] light={0};c.runOnClient(mc->{check(baked(mc,hand,true)==5&&baked(mc,hand,false)==5,"Actual native baked lit hand models glow weakly in both views");light[0]=nearbyLight(mc);check(light[0]>0,"Weak pipe light enters the existing native dynamic light engine");});c.takeScreenshot("2819-weak-idle-embers-first-person-"+hand);c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(4);c.takeScreenshot("2819-weak-idle-embers-third-person-"+hand);c.getInput().holdMouse(3);c.waitTicks(15);c.runOnClient(mc->{int first=baked(mc,hand,true),third=baked(mc,hand,false),near=nearbyLight(mc);check(first==15&&third==15&&near>light[0],"Using emission first="+first+" third="+third+" near="+near+" idle="+light[0]+" using="+mc.player.isUsingItem()+" same="+(mc.player.getUseItem()==mc.player.getItemInHand(hand)));});c.takeScreenshot("2819-bright-inhaling-embers-third-person-"+hand);c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(4);c.takeScreenshot("2819-bright-inhaling-embers-first-person-"+hand);c.getInput().releaseMouse(3);c.waitTicks(7);c.runOnClient(mc->check(baked(mc,hand,true)==5,"Releasing immediately restores weak ember brightness"));
            }
            Cigar2820ClientCases.run(c,server);
            server.accept(p->{var s=p.getOffhandItem();s.set(DataComponents.CUSTOM_NAME,Component.literal("Saved pipe2819"));stored.set(Tobacco.fuel(s).remaining(Tobacco.now()));p.inventoryMenu.broadcastChanges();});c.takeScreenshot("2819-release-restores-low-glow-and-fuel");
        }
        try(var world=save.open()){world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();Cigar2820ClientCases.reopened(p);var pipe=p.getOffhandItem();check(Tobacco.lit(pipe)&&pipe.getHoverName().getString().equals("Saved pipe2819")&&Math.abs(Tobacco.fuel(pipe).remaining(Tobacco.now())-stored.get())<80&&MaterialPouch.get(p).getItem(24).getCount()==1,"Actual disk reopen retains charged lit pipe, partial fuel and exact owned powder count");});c.takeScreenshot("2819-real-disk-reopen-preserves-partial-fuel-and-powder");}
        PrimitiveSurvival.LOGGER.info("PIPE2819_CLIENT_OK baselineWalk={} inhaleWalk={} actualInventoryAndPouchFill=true tooltipTwoLines=true weak5Bright15Coals=true dynamic3to6Light=true bothHandsViews=true diskReopen=true",distance[0],distance[1]);
    }
}
