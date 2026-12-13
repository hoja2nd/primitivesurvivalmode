package dev.primitivesurvival.test;

import com.google.gson.JsonElement;
import dev.primitivesurvival.*;
import dev.primitivesurvival.appearance.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.appearance.AppearanceTextures;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.equipment.PlateArmor;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class Crowding287ClientTest implements FabricClientGameTest {
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    private static Object field(Object o,String name){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new AssertionError(e);}}
    private static void close(ClientGameTestContext c){c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(4);}
    private static void hover(ClientGameTestContext c,int index){double[] cursor=new double[2];c.runOnClient(mc->{var screen=mc.gui.screen();var at=(ContainerScreenAccessor)screen;var slot=mc.player.containerMenu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==index).findFirst().orElseThrow();cursor[0]=(at.primitive$getLeft()+slot.x+8)*(double)mc.getWindow().getScreenWidth()/screen.width;cursor[1]=(at.primitive$getTop()+slot.y+8)*(double)mc.getWindow().getScreenHeight()/screen.height;});c.getInput().setCursorPos(cursor[0],cursor[1]);c.waitTicks(4);}
    private static void appearance(ClientGameTestContext c,Map<UUID,AppearanceProfile> profiles){
        c.runOnClient(mc->{for(var e:profiles.entrySet()){
            var n=mc.level.entitiesForRendering().iterator();TribeNpc npc=null;while(n.hasNext()){var entity=n.next();if(entity.getUUID().equals(e.getKey())){npc=(TribeNpc)entity;break;}}check(npc!=null,"Actual synced helmet NPC exists");
            var renderer=mc.getEntityRenderDispatcher().getRenderer(npc);var state=(TribeRenderer.State)renderer.createRenderState(npc,0);
            var expected=npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty()?e.getValue():e.getValue().with(3,0);
            check(field(state,"texture").equals(AppearanceTextures.texture(expected,npc.culture())),"Actual native render state uses bald only while helmet is equipped");check(npc.appearance().equals(e.getValue()),"Original hairstyle, skin, eyes and beard remain unchanged");
        }});
    }
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var profiles=new LinkedHashMap<UUID,AppearanceProfile>();var encoded=new ArrayList<JsonElement>();var helmets=List.of(Items.IRON_HELMET,PlateArmor.ITEMS.get("bronze_helmet"),PlateArmor.ITEMS.get("brass_helmet"),Items.GOLDEN_HELMET,MeteoricIron.ITEMS.get("meteoric_iron_helmet"));var gallery=new ArrayList<TribeNpc>();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Tribal passing helmets and meteoric balance287");ui.setAllowCommands(true);}).create()){
            save=world.getWorldSave();world.getConnection().waitForChunksRender();Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));var pair=new AtomicReference<TribeNpc[]>();
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();Recipe282Cases.reset(p);p.teleportTo(6.5,231,8);pair.set(Crowding287Cases.pair(p.level(),new BlockPos(0,220,0),.9));});c.getInput().lookAt(180,55);c.waitFor(mc->mc.level.getEntity(pair.get()[0].getId())!=null&&mc.level.getEntity(pair.get()[1].getId())!=null);c.takeScreenshot("287-opposing-corridor-before-delayed-release");
            boolean seen=false;int[] first={-1};
            for(int t=0;t<300;t++){
                c.waitTicks(1);boolean[] active={false},done={false};server.accept(p->{var a=pair.get()[0];var b=pair.get()[1];active[0]=TribeCrowding.passing(a,b);done[0]=a.getX()>8&&b.getX()<3.5;check(!a.noPhysics&&!b.noPhysics,"Both native walkers retain solid block physics");});
                if(active[0]&&!seen){seen=true;first[0]=t;c.waitFor(mc->{var a=(TribeNpc)mc.level.getEntity(pair.get()[0].getId());var b=(TribeNpc)mc.level.getEntity(pair.get()[1].getId());return a!=null&&b!=null&&TribeCrowding.passing(a,b);});c.takeScreenshot("287-actual-client-synced-pair-release");}
                if(done[0]&&seen)break;
            }
            check(seen,"Actual native corridor movement entered a delayed release episode");server.accept(p->{var a=pair.get()[0];var b=pair.get()[1];check(a.getX()>8&&b.getX()<3.5,"Both native walkers passed and continued to their goals");check(!TribeCrowding.passing(a,b),"Separated NPCs have normal pushing again");});c.takeScreenshot("287-both-native-walkers-passed-and-separated");
            server.accept(p->{for(var n:pair.get())n.discard();for(var at:BlockPos.betweenClosed(new BlockPos(-3,220,4),new BlockPos(16,220,18)))p.level().setBlock(at,Blocks.STONE.defaultBlockState(),2);
                for(int i=0;i<6;i++){var n=Crowding287Cases.npc(p.level(),UUID.randomUUID(),i*2.2,221,8);n.setNoAi(true);n.prepareEquipment();var profile=AppearanceProfile.DEFAULT.with(3,1+i%4).with(4,2);n.visualAppearance(profile,"woodland");n.setItemSlot(EquipmentSlot.HEAD,i<5?new ItemStack(helmets.get(i)):ItemStack.EMPTY);n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(i==4?MeteoricIron.ITEMS.get("meteoric_iron_chestplate"):Items.IRON_CHESTPLATE));n.setYRot(0);n.setYHeadRot(0);n.yBodyRot=0;profiles.put(n.getUUID(),profile);gallery.add(n);}p.teleportTo(5.5,221,16);
            });c.getInput().lookAt(180,3);c.waitTicks(15);appearance(c,profiles);c.takeScreenshot("287-five-helmet-metals-bald-and-bareheaded-control");
            server.accept(p->{gallery.getFirst().setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);p.teleportTo(0,221,11.5);});c.getInput().lookAt(180,0);c.waitTicks(8);appearance(c,profiles);c.takeScreenshot("287-removing-helmet-restores-original-hair");server.accept(p->gallery.getFirst().setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET)));c.waitTicks(8);appearance(c,profiles);c.takeScreenshot("287-replacing-helmet-hides-hair-again");
            server.accept(p->{for(var item:List.of(MeteoricIron.ITEMS.get("meteoric_iron_knife"),MetalWeapons.ITEMS.get("meteoric_iron_longsword"),MeteoricIron.ITEMS.get("meteoric_iron_helmet"),MeteoricIron.ITEMS.get("meteoric_iron_chestplate")))for(boolean etch:new boolean[]{false,true}){var stack=new ItemStack(item);if(etch)stack=MeteoricFinish.finish(stack);stack.setDamageValue(17);encoded.add(ItemStack.CODEC.encodeStart(p.level().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),stack).getOrThrow());p.getInventory().add(stack);}p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(8);c.runOnClient(mc->{mc.options.advancedItemTooltips=true;for(int i=0;i<8;i++){var stack=mc.player.getInventory().getItem(i);if(i<4)check(stack.getMaxDamage()==375&&CombatRules.damage(stack)==(i<2?6:9),"Actual synced raw/etched weapon stats");else check(stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,0,i<6?EquipmentSlot.HEAD:EquipmentSlot.CHEST)==(i<6?5:13),"Actual synced raw/etched armor stats");}});
            for(int i=0;i<8;i++){hover(c,i);c.takeScreenshot("287-meteoric-native-tooltip-"+i);}close(c);
        }
        try(var world=save.open()){
            world.getConnection().waitForChunksRender();world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var expected:encoded)check(p.getInventory().getNonEquipmentItems().stream().filter(i->!i.isEmpty()).anyMatch(i->ItemStack.CODEC.encodeStart(p.level().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),i).getOrThrow().equals(expected)),"Real player.dat reopen retains every revised raw/etched stat and consumed wear");for(var e:profiles.entrySet()){var n=(TribeNpc)p.level().getEntity(e.getKey());check(n!=null&&n.crowdPassWith()<0&&n.appearance().equals(e.getValue()),"Reopen retains original NPC hair and never a passing state");}p.teleportTo(5.5,221,16);});c.getInput().lookAt(180,3);c.waitTicks(10);appearance(c,profiles);c.takeScreenshot("287-helmet-hair-and-native-equipment-after-disk-reopen");
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual Iris shader enabled");}catch(Exception e){throw new AssertionError(e);}});
        }
        PrimitiveSurvival.LOGGER.info("CROWDING_EQUIPMENT287_CLIENT_OK realNativePairPassed=true syncedPair=true normalAfterSeparation=true fiveHelmetMetalsBald=true helmetRemovalRestoresHair=true originalProfilesUnchanged=true eightNativeTooltipStats=true realDiskReopen=true");
    }
}
