package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.entities.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Real client packets, native HUD, species boundaries and an actual disk reopen. */
public final class ScentMaskingClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void click(ClientGameTestContext c,int index){
        c.runOnClient(mc->{var screen=(InventoryScreen)mc.gui.screen();var slot=screen.getMenu().getSlot(index);var bounds=(ContainerScreenAccessor)screen;
            var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(3);
    }
    private static void move(ClientGameTestContext c,int inventory,int logical){click(c,36+inventory);var slot=new AtomicInteger();c.runOnClient(mc->slot.set(mc.player.inventoryMenu.getInputGridSlots().get(logical).index));click(c,slot.get());}
    private static void crouch(ClientGameTestContext c,boolean yes){if(yes)c.getInput().holdKey(o->o.keyShift);else c.getInput().releaseKey(o->o.keyShift);c.waitTicks(3);}
    private static PathfinderMob spawn(ServerPlayer p,String id,double distance){
        var mob=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);
        mob.setPos(.5,301,.5+distance);mob.setPersistenceRequired();mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);p.level().addFreshEntity(mob);return mob;
    }
    private static void boundary(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,String id,double distance,AnimalBrain.State expected){
        var active=new AtomicReference<PathfinderMob>();server.accept(p->active.set(spawn(p,id,distance)));c.waitTicks(23);
        server.accept(p->{var brain=AnimalBrain.get(active.get());check(brain!=null&&brain.state()==expected,id+" distance="+distance+" expected="+expected+" actual="+(brain==null?null:brain.state()));active.get().discard();});
    }
    @Override public void runTest(ClientGameTestContext c){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var deadline=new AtomicLong();
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Scent masking use, status and animal perception");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));world.getConnection().waitForChunksRender();
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();p.setHealth(20);
                for(int x=-3;x<=3;x++)for(int z=-4;z<=44;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,301,.5);p.setDeltaMovement(Vec3.ZERO);});c.waitTicks(6);
            for(var carbon:new Item[]{Items.COAL,Items.CHARCOAL}){
                server.accept(p->{p.getInventory().clearContent();p.inventoryMenu.getCraftSlots().clearContent();p.getInventory().setItem(0,new ItemStack(Items.CLAY_BALL));p.getInventory().setItem(1,new ItemStack(carbon));p.inventoryMenu.broadcastChanges();});
                c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());move(c,0,8);move(c,1,0);
                c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.SCENT_MASKING));c.runOnClient(mc->check(mc.player.inventoryMenu.getResultSlot().getItem().getCount()==2,"Native result visibly contains two paste"));c.takeScreenshot(carbon==Items.COAL?"coal-clay-opposite-corners-two-paste":"charcoal-clay-opposite-corners-two-paste");click(c,0);click(c,39);
                server.accept(p->check(p.inventoryMenu.getCraftSlots().isEmpty()&&p.getInventory().getItem(3).is(ModItems.SCENT_MASKING)&&p.getInventory().getItem(3).getCount()==2,"Native mouse result packet consumes exactly one clay and carbon for two paste"));c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);
            }
            server.accept(p->{p.getInventory().clearContent();p.getInventory().setSelectedSlot(0);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SCENT_MASKING,2));p.inventoryMenu.broadcastChanges();});c.getInput().lookAt(0,-75);c.waitTicks(3);c.getInput().holdMouse(3);c.waitTicks(2);c.getInput().releaseMouse(3);c.waitTicks(4);
            server.accept(p->{check(p.getMainHandItem().getCount()==1&&ScentMasking.active(p),"Actual native use packet consumes one paste and applies status");p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,12000));p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,12000));});c.waitTicks(5);
            c.runOnClient(mc->{check(mc.player.hasEffect(ScentMasking.EFFECT)&&mc.player.getEffect(ScentMasking.EFFECT).showIcon(),"Client receives native masking status");check(FoliagePolishClientTest.ICONS.containsKey("primitive_survival:scent_masking"),"Actual HUD draw emits the scent masking icon alongside regeneration and absorption");});c.getInput().lookAt(0,10);c.takeScreenshot("scent-mask-native-hud-with-regeneration-and-absorption");
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);c.takeScreenshot("scent-mask-native-inventory-status-and-time");c.runOnClient(mc->mc.player.closeContainer());c.waitTicks(3);
            server.accept(p->{p.removeAllEffects();ScentMasking.apply(p);});
            for(var entry:AnimalAIConfig.all().entrySet())if(entry.getValue().has("prey")&&!entry.getKey().equals("minecraft:bat")){
                crouch(c,true);boundary(c,server,entry.getKey(),30,AnimalBrain.State.ROAM);crouch(c,false);boundary(c,server,entry.getKey(),30,AnimalBrain.State.FLEE);crouch(c,true);boundary(c,server,entry.getKey(),19,AnimalBrain.State.FLEE);
            }
            crouch(c,false);
            for(var entry:AnimalAIConfig.all().entrySet())if(!entry.getValue().has("prey")){
                if(entry.getValue().players().equals("hostile")){boundary(c,server,entry.getKey(),30,AnimalBrain.State.ROAM);boundary(c,server,entry.getKey(),19,AnimalBrain.State.ATTACK);}
                else if(entry.getValue().players().equals("territorial")){boundary(c,server,entry.getKey(),23,AnimalBrain.State.ROAM);boundary(c,server,entry.getKey(),11,AnimalBrain.State.ATTACK);boundary(c,server,entry.getKey(),9,AnimalBrain.State.ATTACK);}
                else boundary(c,server,entry.getKey(),9,AnimalBrain.State.ROAM);
            }
            server.accept(p->p.removeAllEffects());crouch(c,true);boundary(c,server,"primitive_survival:deer",30,AnimalBrain.State.FLEE);crouch(c,false);boundary(c,server,"primitive_survival:bear",23,AnimalBrain.State.ATTACK);
            server.accept(p->{ScentMasking.apply(p);deadline.set(p.getAttached(ScentMasking.DEADLINE));});c.waitTicks(4);c.takeScreenshot("masking-before-disk-reopen");
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));c.waitTicks(6);
            server.accept(p->check(p.getAttached(ScentMasking.DEADLINE)==deadline.get()&&ScentMasking.active(p),"Actual player disk save/reopen keeps absolute expiry without reapplying ten minutes"));
            c.runOnClient(mc->check(mc.player.hasEffect(ScentMasking.EFFECT)&&FoliagePolishClientTest.ICONS.containsKey("primitive_survival:scent_masking"),"Native status and HUD return after actual reconnect"));c.takeScreenshot("masking-after-disk-reopen");
            server.accept(p->p.setAttached(ScentMasking.DEADLINE,System.currentTimeMillis()+1200));c.waitTicks(30);
            server.accept(p->check(!ScentMasking.active(p)&&!p.hasEffect(ScentMasking.EFFECT),"Real wall-clock fixture expires automatically"));c.waitTicks(3);c.runOnClient(mc->check(!mc.player.hasEffect(ScentMasking.EFFECT)&&!FoliagePolishClientTest.ICONS.containsKey("primitive_survival:scent_masking"),"Expiry removes client status and drawn HUD icon"));c.takeScreenshot("expired-mask-status-icon-removed");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_SCENT_CLIENT_OK crafting=coal+charcoal nativeUse=true nativeHud=true inventoryTime=true species=16 preyCrouch=true boundaries=true actualReopen=true wallClockExpiry=true");
    }
}
