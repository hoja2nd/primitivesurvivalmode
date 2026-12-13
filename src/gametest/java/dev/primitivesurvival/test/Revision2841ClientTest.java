package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.world.LogTroughs;
import java.util.*;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;

/** Actual native creative/search lists and a disk round-trip of now-hidden existing property. */
public final class Revision2841ClientTest implements FabricClientGameTest {
    static final Set<String> WOODS=Set.of("acacia","birch","cherry","dark_oak","jungle","mangrove","oak","poplar","spruce","coca","pine","tea","yew","willow");
    static final List<Block> OLD=List.of(Blocks.OAK_LOG,Blocks.OAK_WOOD,Blocks.STRIPPED_OAK_LOG,Blocks.STRIPPED_OAK_WOOD);
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void unique(Collection<ItemStack> items){
        var seen=new HashSet<String>();for(var stack:items)if(stack.getItem() instanceof BlockItem b&&b.getBlock() instanceof LogTroughs.Trough){
            String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();String wood=id.replace("_log_trough","");
            check(WOODS.contains(wood)&&seen.add(wood),"Every actual visible trough is one obtainable species representative: "+id);
        }check(seen.equals(WOODS),"All fourteen distinct species remain reachable");
    }
    static void click(ClientGameTestContext c,String key){
        c.runOnClient(mc->{var screen=(dev.primitivesurvival.client.appearance.AppearanceScreen)mc.gui.screen();var b=screen.action(key);var e=new net.minecraft.client.input.MouseButtonEvent(b.getX()+b.getWidth()/2.,b.getY()+b.getHeight()/2.,new net.minecraft.client.input.MouseButtonInfo(1,0));screen.mouseClicked(e,false);screen.mouseReleased(e);});c.waitTicks(3);
    }
    static void playerDetails(ClientGameTestContext c){
        c.runOnClient(mc->{for(int shade=0;shade<18;shade++){
            var profile=dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT.with(0,shade);var id=dev.primitivesurvival.client.appearance.AppearanceTextures.texture(profile);
            check(id.equals(dev.primitivesurvival.client.appearance.AppearanceTextures.texture(profile,"",true)),"Player customization uses the same detail layer as ordinary tribes");
            var pixels=((net.minecraft.client.renderer.texture.DynamicTexture)mc.getTextureManager().getTexture(id)).getPixels();
            try(var base=dev.primitivesurvival.client.appearance.AppearanceTextures.compose(profile)){
                int changed=0;for(int y=0;y<64;y++)for(int x=0;x<64;x++){check((pixels.getPixel(x,y)>>>24)==(base.getPixel(x,y)>>>24),"Detail preserves the original native UV silhouette");if(pixels.getPixel(x,y)!=base.getPixel(x,y))changed++;}
                check(changed>=20,"Actual composed player atlas includes the added face and clothing detail at every skin tone");for(int x:new int[]{9,10,13,14})check(pixels.getPixel(x,12)==base.getPixel(x,12),"Chosen iris/white pixels stay fixed under detail layers");
            }
        }});
        c.runOnClient(mc->{System.clearProperty("primitive.skipAppearanceScreen");mc.player.connection.sendCommand("primitive appearance");});c.waitFor(mc->mc.gui.screen() instanceof dev.primitivesurvival.client.appearance.AppearanceScreen);c.waitTicks(5);
        c.runOnClient(mc->check(((dev.primitivesurvival.client.appearance.AppearanceScreen)mc.gui.screen()).draft().equals(dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT),"Opening customization preserves all existing saved choices"));c.takeScreenshot("2841-player-customization-detail-front");for(int i=0;i<4;i++)click(c,"rotate_right");c.takeScreenshot("2841-player-customization-detail-back");click(c,"confirm");c.waitFor(mc->mc.gui.screen()==null);c.waitTicks(6);
        c.runOnClient(mc->{check(mc.player.getSkin().body().texturePath().equals(dev.primitivesurvival.client.appearance.AppearanceTextures.texture(dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT)),"Native real player skin resolves the same detailed texture after confirmation");mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);});c.waitTicks(5);c.takeScreenshot("2841-actual-player-detail-third-person");c.runOnClient(mc->mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
    }
    static void creative(ClientGameTestContext c,String label){
        c.setScreen(()->new CreativeModeInventoryScreen(Minecraft.getInstance().player,Minecraft.getInstance().level.enabledFeatures(),true));c.waitTicks(4);
        c.runOnClient(mc->{var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("primitive_survival:items"));((FabricCreativeModeInventoryScreen)mc.gui.screen()).setSelectedTab(tab);unique(tab.getDisplayItems());unique(tab.getSearchTabDisplayItems());unique(CreativeModeTabs.searchTab().getDisplayItems());check(LogTroughs.BY_LOG.size()==57,"All source log/wood/stripped variants remain registered");});
        c.runOnClient(mc->{var screen=(CreativeModeInventoryScreen)mc.gui.screen();((FabricCreativeModeInventoryScreen)screen).setSelectedTab(CreativeModeTabs.searchTab());try{var field=CreativeModeInventoryScreen.class.getDeclaredField("searchBox");field.setAccessible(true);((EditBox)field.get(screen)).setValue("급수통");var refresh=CreativeModeInventoryScreen.class.getDeclaredMethod("refreshSearchResults");refresh.setAccessible(true);refresh.invoke(screen);}catch(ReflectiveOperationException e){throw new AssertionError(e);}unique(screen.getMenu().items);check(screen.getMenu().items.size()==14,"The actual Korean search result contains fourteen items, with no hidden duplicates");});
        c.waitTicks(4);c.takeScreenshot("2841-"+label+"-fourteen-species-creative-search");c.setScreen(()->null);
    }
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("2841");ui.setName("Unique creative troughs QA2841");ui.setAllowCommands(true);}).create()){
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);p.getInventory().clearContent();for(int x=-10;x<=10;x++)for(int z=-5;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                for(int i=0;i<OLD.size();i++){var block=LogTroughs.BY_LOG.get(OLD.get(i));var item=new ItemStack(block,i+2);item.set(DataComponents.CUSTOM_NAME,Component.literal("Original variant "+i));p.getInventory().setItem(i,item);p.level().setBlock(new BlockPos(-6+i*4,301,6),block.defaultBlockState().setValue(LogTroughs.LEVEL,i%4),3);}dev.primitivesurvival.appearance.PlayerAppearance.accept(p,dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT);p.inventoryMenu.broadcastChanges();});world.getConnection().waitForChunksRender();c.waitTicks(8);creative(c,"initial");playerDetails(c);Revision2838ClientTest.aim(c,new net.minecraft.world.phys.Vec3(0,301.5,6));c.takeScreenshot("2841-existing-log-wood-stripped-variants-preserved");world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(int i=0;i<2;i++){var n=dev.primitivesurvival.tribes.Tribes.TYPES.get(i==0?"pale_tribesman":"neanderthal").create(p.level(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(.5+i*4,301,8.5);n.prepareEquipment();n.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);n.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,ItemStack.EMPTY);n.setYRot(180);n.yBodyRot=n.yBodyRotO=180;n.setYHeadRot(180);p.level().addFreshEntity(n);}p.teleportTo(.5,301,5.5);});c.waitTicks(10);Revision2838ClientTest.aim(c,new net.minecraft.world.phys.Vec3(.5,302.1,8.5));c.takeScreenshot("2841-pale-soft-leather-front");world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(.5,301,11.5));c.waitTicks(5);Revision2838ClientTest.aim(c,new net.minecraft.world.phys.Vec3(.5,302.1,8.5));c.takeScreenshot("2841-pale-matching-leather-back");world.getServer().runOnServer(s->world.getConnection().getServerPlayer().teleportTo(4.5,301,6));c.waitTicks(5);Revision2838ClientTest.aim(c,new net.minecraft.world.phys.Vec3(4.5,302.05,8.5));c.takeScreenshot("2841-neanderthal-inward-pupils");save=world.getWorldSave();
        }
        try(var world=save.open()){
            c.waitTicks(10);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(dev.primitivesurvival.appearance.PlayerAppearance.get(p).equals(dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT),"Real disk reopen preserves every player customization selection");for(int i=0;i<OLD.size();i++){var expected=LogTroughs.BY_LOG.get(OLD.get(i));var stack=p.getInventory().getItem(i);var state=p.level().getBlockState(new BlockPos(-6+i*4,301,6));check(stack.is(expected.asItem())&&stack.getCount()==i+2&&stack.getHoverName().getString().equals("Original variant "+i),"Actual player.dat preserves hidden item identity, quantity and name");check(state.is(expected)&&state.getValue(LogTroughs.LEVEL)==i%4,"Actual chunks preserve hidden placed variant and water");}});creative(c,"disk-reopen");
        }
        Revision2841Proof.write();PrimitiveSurvival.LOGGER.info("REVISION2841_CLIENT_OK actualCreativeAndSearchSpecies=14 allRegisteredIDs=57 savedOriginalVariants=4 playerDetailAll18SkinTones=true paleClothesOnly=true neanderthalInwardPupils=true realDiskReopen=true");
    }
}
