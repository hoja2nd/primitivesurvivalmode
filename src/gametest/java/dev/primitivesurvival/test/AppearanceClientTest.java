package dev.primitivesurvival.test;

import com.mojang.authlib.GameProfile;
import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.client.appearance.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;

/** Native UI mouse actions, real C2S/S2C packets, remote UUIDs and an actual disk reopen. */
public final class AppearanceClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void click(ClientGameTestContext c,String key){c.runOnClient(mc->{var screen=(AppearanceScreen)mc.gui.screen();var button=screen.action(key);var mouse=new MouseButtonEvent(button.getX()+button.getWidth()/2.,button.getY()+button.getHeight()/2.,new MouseButtonInfo(1,0));check(screen.mouseClicked(mouse,false),"Real mouse click reaches "+key);screen.mouseReleased(mouse);});c.waitTicks(2);}
    @Override public void runTest(ClientGameTestContext c){
        var languageReload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        c.runOnClient(mc->{mc.getLanguageManager().setSelected("ko_kr");languageReload.set(mc.reloadResourcePacks());});c.waitFor(mc->languageReload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var selected=new AtomicReference<AppearanceProfile>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Character creation 0.16.0");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");check(PlayerAppearance.get(p)==null,"First login does not silently save a default");});
            c.waitFor(mc->mc.gui.screen() instanceof AppearanceScreen);c.waitTicks(5);c.takeScreenshot("first-join-character-creation");
            click(c,"cancel");c.runOnClient(mc->check(!(mc.gui.screen() instanceof AppearanceScreen),"Cancel closes only the draft; actual="+mc.gui.screen()));server.accept(p->check(PlayerAppearance.get(p)==null,"Cancel does not persist a profile"));
            c.runOnClient(mc->mc.player.connection.sendCommand("primitive appearance"));c.waitFor(mc->mc.gui.screen() instanceof AppearanceScreen);
            c.runOnClient(mc->{var screen=(AppearanceScreen)mc.gui.screen();check(screen.action("next_5")==null&&screen.action("next_6")==null&&screen.draft().bodyHair()==0&&screen.draft().eyeShape()==0,"Body hair and eye-shape controls are removed and fixed");});
            for(int field=0;field<AppearanceCatalog.EDITABLE_FIELDS;field++){
                final int f=field;var before=new AtomicReference<AppearanceProfile>();c.runOnClient(mc->before.set(((AppearanceScreen)mc.gui.screen()).draft()));click(c,"next_"+field);
                c.runOnClient(mc->{var after=((AppearanceScreen)mc.gui.screen()).draft();check(after.value(f)==AppearanceCatalog.cycle(f,before.get().value(f),1),"Independent preset cycling");for(int i=0;i<7;i++)if(i!=f)check(after.value(i)==before.get().value(i),"Changing one field preserves every other choice");});
                click(c,"random_"+field);c.runOnClient(mc->check(AppearanceCatalog.valid(((AppearanceScreen)mc.gui.screen()).draft()),"Per-field random remains valid"));
            }
            click(c,"random_all");c.takeScreenshot("randomized-character-preview");
            for(int i=0;i<4;i++){click(c,"rotate_right");c.takeScreenshot("rotated-character-"+i);}
            c.runOnClient(mc->{
                check(AppearanceCatalog.count(0)==18,"Eighteen append-only realistic skin shades");
                for(int eye=0;eye<3;eye++)for(int beard=0;beard<5;beard++)for(int hair=0;hair<5;hair++){
                    var p=new AppearanceProfile(17,4,3,hair,beard,2,eye);var colors=AppearanceCatalog.palette(1,4);var skin=AppearanceCatalog.palette(0,17);
                    try(var pixels=AppearanceTextures.compose(p)){
                        for(int x:new int[]{9,14})check(pixels.getPixel(x,12)==0xfff4f1df,"Outer whites stay at Steve coordinates for all styles");
                        check(p.bodyHair()==0&&p.eyeShape()==0,"Legacy body hair and eye styles normalize before rendering");
                        for(int x:new int[]{10,13})check(pixels.getPixel(x,12)==colors[1],"Square iris stays at Steve coordinates under every beard");
                        check(pixels.getPixel(9,13)==skin[2]&&pixels.getPixel(14,13)==skin[1],"Skin gap separates beard and fixed eye row");
                    }
                }
            });
            for(int i=0;i<18;i++){click(c,"next_0");if(i%3==0)c.takeScreenshot("expanded-skin-choice-"+i);}
            // The new darkest shade must persist through real network submit, reopen and respawn.
            var target=new AppearanceProfile(17,4,3,3,4,2,0);
            for(int f=0;f<7;f++){final int field=f;int[] n={0};c.runOnClient(mc->n[0]=0);for(int i=0;i<AppearanceCatalog.count(field);i++){c.runOnClient(mc->n[0]=((AppearanceScreen)mc.gui.screen()).draft().value(field));if(n[0]==target.value(field))break;click(c,"next_"+field);}}
            for(int i=0;i<4;i++)click(c,"rotate_right");
            c.runOnClient(mc->selected.set(((AppearanceScreen)mc.gui.screen()).draft()));c.takeScreenshot("chosen-character-before-confirm");click(c,"confirm");
            c.waitFor(mc->mc.gui.screen()==null&&selected.get().equals(AppearanceClient.profile(mc.player.getUUID())));
            server.accept(p->check(selected.get().equals(PlayerAppearance.get(p)),"Real submit packet was validated and persisted by the server"));
            c.runOnClient(mc->{var profile=selected.get();var id=AppearanceTextures.texture(profile);check(mc.player.getSkin().body().texturePath().equals(id),"Native first-person and third-person player skin use composed texture");check(mc.player.getSkin().model()==net.minecraft.world.entity.player.PlayerModelType.WIDE,"Generated atlas and native arm width agree");var pixels=((DynamicTexture)mc.getTextureManager().getTexture(id)).getPixels();check(pixels.getWidth()==64&&pixels.getHeight()==64,"Real GPU source uses native 64x64 UV");try{pixels.writeToFile(Path.of("appearance-selected.png"));}catch(java.io.IOException e){throw new AssertionError(e);}});
            c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));c.waitTicks(4);c.takeScreenshot("saved-character-third-person");
            c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));c.waitTicks(3);c.takeScreenshot("saved-character-first-person-hands");
            // The second server identity broadcasts a real State packet to this connected client.
            var remoteId=UUID.fromString("25f918ee-91ab-4bab-9631-a3c929835c42");var remoteProfile=new AppearanceProfile(0,3,5,2,1,1,2);
            server.accept(p->{var remote=new ServerPlayer(p.level().getServer(),p.level(),new GameProfile(remoteId,"AppearanceObserver"),net.minecraft.server.level.ClientInformation.createDefault());check(PlayerAppearance.accept(remote,remoteProfile),"A different server UUID can publish its own validated appearance");check(PlayerAppearance.get(p).equals(selected.get()),"Remote choice cannot overwrite local player's appearance");});
            c.waitFor(mc->remoteProfile.equals(AppearanceClient.profile(remoteId)));
            c.runOnClient(mc->{var info=new PlayerInfo(new GameProfile(remoteId,"AppearanceObserver"),false);check(info.getSkin().body().texturePath().equals(AppearanceTextures.texture(remoteProfile)),"Native tab-list player information uses remote synchronized appearance");var remote=new RemotePlayer(mc.level,new GameProfile(remoteId,"AppearanceObserver"));remote.setId(900123);remote.setPos(2,301,.5);mc.level.addEntity(remote);var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(remote);var state=(AvatarRenderState)renderer.createRenderState(remote,0);check(state.skin.body().texturePath().equals(AppearanceTextures.texture(remoteProfile)),"Native remote avatar renderer resolves the other UUID's skin");mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.waitTicks(4);c.takeScreenshot("two-distinct-synchronized-characters");
            server.accept(p->{p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));p.getItemBySlot(EquipmentSlot.CHEST).setDamageValue(7);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_SWORD));dev.primitivesurvival.equipment.ArmShield.set(p,new ItemStack(dev.primitivesurvival.ModItems.PRIMITIVE_SHIELD));});c.waitTicks(4);c.takeScreenshot("custom-character-with-user-fitted-armor");
            c.runOnClient(mc->mc.player.connection.sendCommand("primitive appearance"));c.waitFor(mc->mc.gui.screen() instanceof AppearanceScreen);c.runOnClient(mc->check(((AppearanceScreen)mc.gui.screen()).draft().equals(selected.get()),"Edit command opens stored choices"));c.takeScreenshot("edit-preview-hides-gear-without-mutating-inventory");click(c,"next_0");click(c,"cancel");c.runOnClient(mc->check(AppearanceClient.profile(mc.player.getUUID()).equals(selected.get()),"Canceling later edits preserves committed appearance"));
            var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);c.waitTicks(5);c.takeScreenshot("appearance-after-resource-reload");
            save=world.getWorldSave();
        }
        c.runOnClient(mc->dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("APPEARANCE_DISCONNECT_PENDING level={} connection={} cache={} remote={}",mc.level!=null,mc.getConnection()!=null,AppearanceTextures.cacheSize(),AppearanceClient.profile(UUID.fromString("25f918ee-91ab-4bab-9631-a3c929835c42"))));
        c.waitFor(mc->AppearanceClient.profile(UUID.fromString("25f918ee-91ab-4bab-9631-a3c929835c42"))==null&&AppearanceTextures.cacheSize()==0,600);
        try(var world=save.open()){
            c.waitTicks(15);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();check(selected.get().equals(PlayerAppearance.get(p)),"Actual player.dat disk reopen preserves all seven choices");check(p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==7,"Native armor inventory and wear remain unchanged");});
            c.waitFor(mc->selected.get().equals(AppearanceClient.profile(mc.player.getUUID())));c.runOnClient(mc->check(!(mc.gui.screen() instanceof AppearanceScreen),"Returning players do not receive first-join creation again"));c.takeScreenshot("appearance-after-actual-disk-reopen");
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.hurtServer(p.level(),p.damageSources().genericKill(),10000);});c.waitFor(mc->mc.player!=null&&mc.player.isDeadOrDying());
            c.runOnClient(mc->mc.player.respawn());c.waitFor(mc->mc.player!=null&&!mc.player.isDeadOrDying());c.waitTicks(8);
            world.getServer().runOnServer(s->check(selected.get().equals(PlayerAppearance.get(world.getConnection().getServerPlayer())),"Actual native death and respawn retain the committed character profile"));c.runOnClient(mc->check(selected.get().equals(AppearanceClient.profile(mc.player.getUUID())),"Client keeps the same appearance across native respawn"));c.takeScreenshot("appearance-after-native-death-respawn");
            var shader=new AtomicReference<Object>();c.runOnClient(mc->{try{shader.set(Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null));var config=shader.get().getClass().getMethod("getConfig").invoke(shader.get());config.getClass().getMethod("setShadersEnabledAndApply",boolean.class).invoke(config,false);}catch(ReflectiveOperationException e){throw new AssertionError(e);}});c.waitTicks(22);c.takeScreenshot("custom-appearance-shader-disabled");
            c.runOnClient(mc->{var random=new Random(93);for(int i=0;i<150;i++)AppearanceTextures.texture(AppearanceCatalog.random(random));check(AppearanceTextures.cacheSize()<=128,"Rapid random previews have a bounded GPU cache");});
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_APPEARANCE_CLIENT_OK firstJoin=true nativeMouse=true allSevenFields=true realSubmitAck=true remoteUUIDPacket=true nativeRemoteAvatarAndTab=true cancel=true nativeArmor=true resourceReload=true actualDiskReopen=true cacheBound=128");
    }
}
