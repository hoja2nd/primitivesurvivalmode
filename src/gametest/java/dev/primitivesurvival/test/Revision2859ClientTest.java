package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.fire.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.input.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.client.appearance.*;

/** Real creative slot packets and local/remote skin draw paths, under both renderers. */
public final class Revision2859ClientTest implements FabricClientGameTest {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void one(ClientGameTestContext c){c.runOnClient(mc->{int count=mc.player.getInventory().getNonEquipmentItems().stream().filter(Torches::is).mapToInt(ItemStack::getCount).sum()+(Torches.is(mc.player.getOffhandItem())?mc.player.getOffhandItem().getCount():0)+(Torches.is(mc.player.inventoryMenu.getCarried())?mc.player.inventoryMenu.getCarried().getCount():0);check(count==1,"Creative inventory, offhand and cursor retain exactly one torch, actual="+count);});}
    static void renderPath(net.minecraft.client.player.AbstractClientPlayer player){
        var mc=Minecraft.getInstance();var renderer=(net.minecraft.client.renderer.entity.player.AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(player);var state=(net.minecraft.client.renderer.entity.state.AvatarRenderState)renderer.createRenderState(player,0);var texture=state.skin.body().texturePath();
        try{var method=net.minecraft.client.renderer.entity.LivingEntityRenderer.class.getDeclaredMethod("getRenderType",net.minecraft.client.renderer.entity.state.LivingEntityRenderState.class,boolean.class,boolean.class,boolean.class);method.setAccessible(true);
            check(method.invoke(renderer,state,true,false,false)==net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture),"Visible custom avatar uses opaque cutout for local and remote UUIDs");
            check(method.invoke(renderer,state,false,true,false)==net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentCull(texture),"Native invisible-avatar transparency is preserved");
            check(method.invoke(renderer,state,false,false,false)==null,"An invisible hidden avatar remains hidden");
        }catch(Exception e){throw new RuntimeException(e);}
    }
    static void subjects(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode){
        var remoteId=java.util.UUID.fromString("25f918ee-91ab-4bab-9631-a3c929835c59");var remoteProfile=AppearanceProfile.DEFAULT.with(0,5);
        server.accept(p->{for(var slot:EquipmentSlot.values())p.setItemSlot(slot,ItemStack.EMPTY);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");var remote=new ServerPlayer(p.level().getServer(),p.level(),new com.mojang.authlib.GameProfile(remoteId,"SkinObserver2859"),net.minecraft.server.level.ClientInformation.createDefault());check(PlayerAppearance.accept(remote,remoteProfile),"A second server UUID broadcasts its own validated appearance");});
        c.waitFor(mc->remoteProfile.equals(AppearanceClient.profile(remoteId)));c.runOnClient(mc->{var remote=new net.minecraft.client.player.RemotePlayer(mc.level,new com.mojang.authlib.GameProfile(remoteId,"SkinObserver2859"));remote.setId(900159);remote.setPos(23.3,84,41.5);remote.setYRot(0);remote.setYHeadRot(0);remote.yBodyRot=0;mc.level.addEntity(remote);renderPath(mc.player);renderPath(remote);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);mc.options.fov().set(55);});c.getInput().lookAt(0,0);c.waitTicks(18);c.takeScreenshot("2859-"+mode+"-bare-local-and-remote-skin-night-no-emitter");
        server.accept(p->p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon"));c.waitTicks(18);c.takeScreenshot("2859-"+mode+"-bare-local-and-remote-skin-day-matte");
        if(mode.equals("iris")){Palette2858ClientTest.shader(c,"ComplementaryReimagined_r5.9.3.zip");c.waitTicks(18);c.takeScreenshot("2859-complementary-local-and-remote-skin-day");server.accept(p->p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight"));c.waitTicks(18);c.takeScreenshot("2859-complementary-local-and-remote-skin-night");}
        c.runOnClient(mc->{mc.level.getEntity(900159).discard();mc.options.setCameraType(CameraType.FIRST_PERSON);});
    }
    static final BlockPos CAST=new BlockPos(-4,221,2);
    static void artworkAndCast(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String mode){
        server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.getInventory().clearContent();p.teleportTo(.5,221,.5);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
            p.getInventory().setItem(9,new ItemStack(Items.DECORATED_POT));p.getInventory().setItem(10,Lanterns.refill(new ItemStack(Lanterns.ITEM),LightingClock.now()));p.getInventory().setItem(11,new ItemStack(Lanterns.STONE_ITEM));p.getInventory().setItem(12,new ItemStack(Items.SADDLE));p.getInventory().setItem(13,new ItemStack(dev.primitivesurvival.painting.Painting.BRUSH));p.inventoryMenu.broadcastChanges();});
        c.waitFor(mc->!mc.player.getAbilities().instabuild&&mc.player.getInventory().getItem(13).is(dev.primitivesurvival.painting.Painting.BRUSH));Bread2852ClientTest.inventory(c);
        for(int slot=9;slot<=11;slot++){Bread2852ClientTest.hover(c,slot);c.takeScreenshot("2859-"+mode+"-actual-tooltip-slot-"+slot);}
        Bread2852ClientTest.hover(c,12);c.takeScreenshot("2859-"+mode+"-saddle-and-fuller-brush-icons");Bread2852ClientTest.close(c);
        server.accept(p->{var horse=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setSilent(true);horse.setPos(3.5,221,4.5);horse.setYRot(90);horse.setYHeadRot(90);horse.yBodyRot=90;horse.tameWithName(p);horse.setItemSlot(EquipmentSlot.SADDLE,new ItemStack(Items.SADDLE));p.level().addFreshEntity(horse);p.teleportTo(3.5,221,.5);});
        c.waitFor(mc->mc.player.position().distanceToSqr(new Vec3(3.5,221,.5))<.1);Revision2838ClientTest.aim(c,new Vec3(3.5,222,4.5));c.waitTicks(12);c.takeScreenshot("2859-"+mode+"-saddle-seat-bag-strap-shading-left");
        server.accept(p->p.teleportTo(3.5,221,8.5));c.waitFor(mc->mc.player.position().distanceToSqr(new Vec3(3.5,221,8.5))<.1);Revision2838ClientTest.aim(c,new Vec3(3.5,222,4.5));c.waitTicks(12);c.takeScreenshot("2859-"+mode+"-saddle-seat-bag-strap-shading-right");
        server.accept(p->{p.teleportTo(-3.5,221,2.5);p.level().setBlock(CAST,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)p.level().getBlockEntity(CAST);var mold=new ItemStack(Minerals.COIN_MOLD);mold.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Retained free-position mold"));be.setItem(0,mold);be.setItem(8,new ItemStack(Items.GOLD_INGOT));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,4));p.openMenu(be);});
        c.waitFor(mc->mc.gui.screen() instanceof dev.primitivesurvival.client.FacilityScreen);c.takeScreenshot("2859-"+mode+"-actual-free-position-coin-inputs");c.waitFor(mc->mc.player.containerMenu.getSlot(9).getItem().is(Minerals.GOLD_COIN),350);server.accept(p->{var be=(Container)p.level().getBlockEntity(CAST);check(be.getItem(9).getCount()==9&&be.getItem(8).isEmpty()&&be.getItem(0).is(Minerals.COIN_MOLD),"Real timed manual casting consumes only the ingot and retains the mold in its scattered cell");});c.takeScreenshot("2859-"+mode+"-nine-coins-and-original-mold");Bread2852ClientTest.close(c);
    }
    static void tab(ClientGameTestContext c,CreativeModeTab.Type type){c.runOnClient(mc->{try{var method=CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab",CreativeModeTab.class);method.setAccessible(true);method.invoke(mc.gui.screen(),BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(t->t.getType()==type).findFirst().orElseThrow());}catch(Exception e){throw new RuntimeException(e);}});c.waitTicks(4);}
    static void click(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(AbstractContainerScreen<?>)mc.gui.screen();var b=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)screen;var s=screen.getMenu().getSlot(index);var e=new MouseButtonEvent(b.primitive$getLeft()+s.x+8,b.primitive$getTop()+s.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(6);}
    @Override public void runTest(ClientGameTestContext c){
        String mode=FabricLoader.getInstance().isModLoaded("iris")?"iris":"native";
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Revision2859 rendering and creative slots");ui.setSeed("2859");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));server.accept(Paint2856ClientTest::setup);world.getConnection().waitForChunksRender();
            if(mode.equals("iris"))Palette2858ClientTest.shader(c,Trough2854ClientTest.BLISS);
            Paint2856ClientTest.waterViews(c,server,()->world.getConnection().waitForChunksRender(),"2859-"+mode);
            subjects(c,server,mode);
            server.accept(p->{p.teleportTo(.5,221,.5);p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,net.minecraft.world.item.ItemStack.EMPTY);p.getInventory().setItem(9,new ItemStack(Torches.ITEM));p.inventoryMenu.broadcastChanges();});
            c.waitFor(mc->mc.player.getInventory().getItem(9).is(Torches.ITEM)&&mc.player.getAbilities().instabuild);c.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));c.waitFor(mc->mc.gui.screen() instanceof CreativeModeInventoryScreen);
            tab(c,CreativeModeTab.Type.INVENTORY);
            for(int pass=0;pass<4;pass++){
                click(c,9);one(c);click(c,45);c.waitFor(mc->Torches.is(mc.player.getOffhandItem()));one(c);c.waitTicks(15);click(c,45);one(c);c.waitFor(mc->mc.player.getOffhandItem().isEmpty());click(c,9);one(c);c.waitTicks(15);
                final int n=pass;server.accept(p->PrimitiveSurvival.LOGGER.info("REVISION2859_CREATIVE pass={} inventory={} carried={} offhand={}",n,p.getInventory().countItem(Torches.ITEM),p.inventoryMenu.getCarried(),p.getOffhandItem()));
            }
            c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);server.accept(p->{p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.broadcastFullState();});c.waitTicks(10);c.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));c.waitFor(mc->mc.gui.screen() instanceof CreativeModeInventoryScreen);tab(c,CreativeModeTab.Type.CATEGORY);
            c.runOnClient(mc->{var screen=(CreativeModeInventoryScreen)mc.gui.screen();screen.getMenu().items.clear();screen.getMenu().items.add(new ItemStack(Torches.ITEM));screen.getMenu().scrollTo(0);});click(c,0);tab(c,CreativeModeTab.Type.INVENTORY);click(c,45);c.waitTicks(20);
            c.runOnClient(mc->PrimitiveSurvival.LOGGER.info("REVISION2859_CLIENT_EQUIP offhand={} carried={} slot9={}",mc.player.getOffhandItem(),mc.player.inventoryMenu.getCarried(),mc.player.getInventory().getItem(9)));
            for(int i=0;i<4;i++){click(c,45);one(c);c.waitFor(mc->mc.player.getOffhandItem().isEmpty());click(c,9);one(c);click(c,9);one(c);click(c,45);one(c);c.waitFor(mc->Torches.is(mc.player.getOffhandItem()));c.waitTicks(15);}
            server.accept(p->PrimitiveSurvival.LOGGER.info("REVISION2859_CREATIVE freshCatalog=true inventory={} carried={} offhand={}",p.getInventory().countItem(Torches.ITEM),p.inventoryMenu.getCarried(),p.getOffhandItem()));
            c.takeScreenshot("2859-"+mode+"-creative-torch-after-four-equip-remove-cycles");c.runOnClient(mc->mc.player.closeContainer());c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
            server.accept(p->{check(p.getInventory().countItem(Torches.ITEM)==1,"Server retains exactly one physically equipped torch");p.setGameMode(GameType.SURVIVAL);});c.waitFor(mc->mc.player.getOffhandItem().has(ModComponents.TORCH_DEADLINE));c.waitTicks(30);server.accept(p->check(p.getOffhandItem().has(ModComponents.TORCH_DEADLINE)&&p.getOffhandItem().getDamageValue()>0,"Returning to survival starts normal finite torch wear"));
            artworkAndCast(c,server,mode);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(CAST);check(be!=null&&be.getItem(9).is(Minerals.GOLD_COIN)&&be.getItem(9).getCount()==9&&be.getItem(0).is(Minerals.COIN_MOLD)&&be.getItem(0).getHoverName().getString().equals("Retained free-position mold"),"Actual disk reopen retains nine coins and the same named mold");p.openMenu(be);});
            c.waitFor(mc->mc.gui.screen() instanceof dev.primitivesurvival.client.FacilityScreen&&mc.player.containerMenu.getSlot(9).getItem().is(Minerals.GOLD_COIN)&&mc.player.containerMenu.getSlot(0).getItem().is(Minerals.COIN_MOLD));c.takeScreenshot("2859-"+mode+"-actual-disk-reopen-coins-and-mold");Bread2852ClientTest.close(c);
        }
        Revision2859Proof.write(mode);
        PrimitiveSurvival.LOGGER.info("REVISION2859_CLIENT_OK mode={}",mode);
    }
}
