package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.fire.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Real survival book selection/results, native placement, held particles/light, resource baking and reopen. */
public final class LightingClientTest implements FabricClientGameTest {
    private static final String P="primitive_survival:";
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void reset(ServerPlayer p){p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);p.getInventory().clearContent();dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();((SelectedRecipe)p.inventoryMenu).primitive$select("");}
    private static void click(ClientGameTestContext c,int index){c.runOnClient(mc->{var screen=(InventoryScreen)mc.gui.screen();var slot=screen.getMenu().getSlot(index);var bounds=(ContainerScreenAccessor)screen;var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(4);}
    private static void search(ClientGameTestContext c,String text){c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));}
    private static JsonArray received(InventoryScreen screen){try{var f=InventoryRecipeBook.class.getDeclaredField("recipes");f.setAccessible(true);return ((JsonArray)f.get(InventoryRecipeBook.get(screen))).deepCopy();}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void aim(ClientGameTestContext c,Vec3 target){float[] a=new float[2];c.runOnClient(mc->{var d=target.subtract(mc.player.getEyePosition());a[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));a[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.hypot(d.x,d.z)));});c.getInput().lookAt(a[0],a[1]);c.waitTicks(3);}
    @Override public void runTest(ClientGameTestContext c){
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();c.runOnClient(mc->{mc.options.languageCode="ko_kr";mc.getLanguageManager().setSelected("ko_kr");reload.set(mc.reloadResourcePacks());});c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);
        TestWorldSave save;var at=new BlockPos(0,301,0);long[] deadline={0};
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Lantern and grouped torch book");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{dev.primitivesurvival.crafting.RecipeKnowledge.learn(p,dev.primitivesurvival.crafting.RecipeLessons.LANTERN);p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,-3);for(int x=-8;x<=16;x++)for(int z=-8;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);reset(p);p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
            c.runOnClient(mc->{var rows=received((InventoryScreen)mc.gui.screen());var torches=rows.asList().stream().map(JsonElement::getAsJsonObject).filter(r->r.getAsJsonObject("result").get("item").getAsString().equals(P+"torch")).toList();check(torches.size()==1&&torches.getFirst().getAsJsonArray("book_requirements").size()==3,"Actual network catalog sends one torch card and all three requirements");try{java.nio.file.Files.writeString(java.nio.file.Path.of("lighting-book-catalog.json"),rows.toString());}catch(java.io.IOException e){throw new AssertionError(e);}});
            search(c,"원시 횃불");
            for(int option=0;option<3;option++){
                int method=option;server.accept(p->{reset(p);p.getInventory().setItem(0,new ItemStack(ModItems.BRANCH));p.getInventory().setItem(1,new ItemStack(ModItems.ROPE));p.getInventory().setItem(2,new ItemStack(ModItems.RESIN));p.getInventory().setItem(3,new ItemStack(ModItems.EMBER));if(method<2)p.getInventory().setItem(4,new ItemStack(ModItems.UNLIT_TORCH));if(method==0){var source=new ItemStack(Torches.ITEM);Torches.start(source);p.getInventory().setItem(5,source);}p.inventoryMenu.broadcastChanges();});c.waitTicks(22);
                c.clickScreenButton("원시 횃불");c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Torches.ITEM));
                server.accept(p->check(HandCrafting.selected(p).equals(P+(method==0?"light_torch_torch":method==1?"light_torch_ember":"torch")),"Native book click selects requested priority "+method));c.takeScreenshot("torch-one-card-priority-"+(method+1));click(c,0);
                server.accept(p->{check(p.inventoryMenu.getCarried().is(Torches.ITEM),"Native result click creates one lit torch");check(p.getInventory().contains(s->s.is(ModItems.EMBER))==(method==0),"Ember conservation matches selected priority");});
            }
            search(c,"");
            for(int side:new int[]{3,5}){
                server.accept(p->{reset(p);var grid=p.inventoryMenu.getCraftSlots();for(int i:new int[]{0,1,2,6,7,8})grid.setItem(i,new ItemStack(Minerals.BRONZE_NUGGET));grid.setItem(4,new ItemStack(Items.GLASS_BOTTLE));grid.setItem(side,new ItemStack(ModItems.ROPE));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Lanterns.ITEM));c.takeScreenshot("lantern-six-bronze-bottle-rope-side-"+side);click(c,0);server.accept(p->check(p.inventoryMenu.getCarried().is(Lanterns.ITEM)&&p.inventoryMenu.getCraftSlots().isEmpty(),"Both real mirrored lantern patterns consume exactly their components"));
            }
            server.accept(p->{reset(p);var lamp=new ItemStack(Lanterns.ITEM);lamp.set(DataComponents.CUSTOM_NAME,Component.literal("저장 확인 랜턴"));lamp.set(ModComponents.LANTERN_FUEL,1200000L);p.inventoryMenu.getCraftSlots().setItem(8,lamp);p.inventoryMenu.getCraftSlots().setItem(0,new ItemStack(ModItems.RESIN));HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();});c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Lanterns.ITEM));click(c,0);
            server.accept(p->{var lamp=p.inventoryMenu.getCarried();check(Lanterns.percent(lamp,dev.primitivesurvival.fire.LightingClock.now())==100&&lamp.getHoverName().getString().equals("저장 확인 랜턴"),"Actual partial-fuel refill preserves name and fills100%");p.inventoryMenu.setCarried(ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,lamp);p.getInventory().setItem(0,new ItemStack(ModItems.EMBER));p.inventoryMenu.broadcastChanges();});
            c.setScreen(()->null);c.waitTicks(5);aim(c,new Vec3(.5,305,-2));c.getInput().pressMouse(3);c.waitFor(mc->Lanterns.burning(mc.player.getOffhandItem(),dev.primitivesurvival.fire.LightingClock.now()));c.waitTicks(20);
            c.runOnClient(mc->{check(DynamicTorchLights.emission(mc.player.getOffhandItem())==15,"Actual left-hand lantern is brighter than a torch");check(mc.player.getOffhandItem().get(net.minecraft.core.component.DataComponents.ITEM_MODEL).getPath().equals("bronze_lantern_lit"),"Lit lantern uses wick-attached animated model");});c.takeScreenshot("lit-lantern-offhand-flame-and-light");
            // Move the actual fueled offhand item to the placement hand, then use native mouse raycast.
            server.accept(p->{var lamp=p.getOffhandItem();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.getInventory().setItem(0,lamp);p.inventoryMenu.broadcastChanges();});c.waitTicks(5);aim(c,Vec3.atBottomCenterOf(at).add(0,.001,0));c.getInput().pressMouse(3);world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getBlockState(at).is(Lanterns.BLOCK));c.waitTicks(8);
            c.runOnClient(mc->{var state=mc.level.getBlockState(at);check(state.getValue(Lanterns.LIT)&&state.getLightEmission()==15,"Placed synchronized lantern emits native level15");var parts=new ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();mc.getModelManager().getBlockStateModelSet().get(state).collectParts(net.minecraft.util.RandomSource.create(1),parts);check(parts.size()>0,"Lantern block model actually bakes");});c.takeScreenshot("placed-lit-glass-protector-bronze-dish-rope-wick");
            server.accept(p->{var be=(Lanterns.LanternEntity)p.level().getBlockEntity(at);be.deadline=dev.primitivesurvival.fire.LightingClock.now()-1;be.updateLight();p.getInventory().setItem(0,new ItemStack(ModItems.RESIN));p.inventoryMenu.broadcastChanges();});c.waitTicks(4);aim(c,Vec3.atCenterOf(at));c.getInput().pressMouse(3);c.waitTicks(4);
            server.accept(p->{var be=(Lanterns.LanternEntity)p.level().getBlockEntity(at);check(be.fuel==LightingRules.lanternLifetime()&&be.deadline==0&&p.getMainHandItem().isEmpty(),"Native placed-lamp click fills an expired retained body with one resin");var torch=new ItemStack(Torches.ITEM);Torches.start(torch);p.getInventory().setItem(0,torch);p.inventoryMenu.broadcastChanges();});c.waitTicks(4);c.getInput().pressMouse(3);c.waitTicks(5);
            server.accept(p->check(p.level().getBlockState(at).getValue(Lanterns.LIT)&&p.getMainHandItem().is(Torches.ITEM),"Native torch click ignites a fueled placed lamp without consuming source"));
            server.accept(p->{var torch=p.getMainHandItem();p.getInventory().setItem(0,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,torch);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set midnight");p.inventoryMenu.broadcastChanges();});c.waitTicks(12);c.runOnClient(mc->check(DynamicTorchLights.emission(mc.player.getOffhandItem())==14,"Held torch retains level14"));c.takeScreenshot("held-torch-small-native-flame-next-to-night-lantern");
            var hanging=new BlockPos(4,303,0);server.accept(p->{p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.level().setBlock(hanging.above(),Blocks.STONE.defaultBlockState(),3);p.teleportTo(4.5,301,-2);p.getInventory().setItem(0,Lanterns.refill(new ItemStack(Lanterns.ITEM),dev.primitivesurvival.fire.LightingClock.now()));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);aim(c,Vec3.atBottomCenterOf(hanging.above()).add(0,-.001,0));c.getInput().pressMouse(3);world.getServer().waitFor(s->world.getConnection().getServerPlayer().level().getBlockState(hanging).is(Lanterns.BLOCK));
            server.accept(p->check(p.level().getBlockState(hanging).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING)&&!p.level().getBlockState(hanging).getValue(Lanterns.LIT),"Native ceiling placement preserves full unlit fuel and uses hanging model"));c.waitTicks(6);c.takeScreenshot("ceiling-hanging-full-unlit-lantern");
            if(Boolean.getBoolean("primitive.graphicsEnhanced"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Actual shader pack is active");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            server.accept(p->{var be=(Lanterns.LanternEntity)p.level().getBlockEntity(at);deadline[0]=be.deadline;check(be.deadline>dev.primitivesurvival.fire.LightingClock.now(),"Placed lamp retains its live item deadline");p.getInventory().setItem(1,Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),dev.primitivesurvival.fire.LightingClock.now()),dev.primitivesurvival.fire.LightingClock.now()));p.inventoryMenu.broadcastChanges();});
            Item[] gallery={Items.COPPER_INGOT,Items.IRON_INGOT,Items.GOLD_INGOT,Minerals.BRONZE_INGOT,Minerals.BRASS_INGOT,Minerals.TIN_INGOT,Minerals.LEAD_INGOT,Minerals.ZINC_INGOT,Items.NETHERITE_INGOT,Items.COPPER_NUGGET,Items.IRON_NUGGET,Items.GOLD_NUGGET,Minerals.BRONZE_NUGGET,Minerals.CASSITERITE,Minerals.GALENA,Minerals.HALITE,Items.DIAMOND,Items.EMERALD,Items.LAPIS_LAZULI,Items.QUARTZ,Items.AMETHYST_SHARD};
            server.accept(p->{for(int i=0;i<gallery.length;i++)p.getInventory().setItem(9+i,new ItemStack(gallery[i]));p.inventoryMenu.broadcastChanges();});c.waitTicks(5);c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));c.waitTicks(5);
            c.runOnClient(mc->{var resolver=new net.minecraft.client.renderer.item.ItemModelResolver(mc.getModelManager());for(var item:gallery){var render=new net.minecraft.client.renderer.item.ItemStackRenderState();resolver.updateForLiving(render,new ItemStack(item),ItemDisplayContext.GUI,mc.player);check(!render.isEmpty(),"Redesigned native-ID item bakes: "+item);}});c.takeScreenshot("native-shape-metals-realistic-minerals-and-gems");
            server.accept(p->{String[] ids={"willow_log","coca_log","tea_log","willow_leaves","coca_leaf_block","tea_leaf_block","willow_sapling","coca_bush","tea_bush","fiber_bed","small_hearth","large_hearth","pine_log","pine_leaves","pine_sapling","copper_still","metal_distiller","whetstone","iron_pickaxe","rough_ruby","ruby","rough_sapphire","sapphire","rough_garnet","garnet","rough_opal","opal"};for(int i=0;i<ids.length;i++)p.getInventory().setItem(9+i,new ItemStack(RecipeCatalog.item(ids[i].equals("iron_pickaxe")?"minecraft:iron_pickaxe":P+ids[i])));p.inventoryMenu.broadcastChanges();});c.waitTicks(8);c.takeScreenshot("actual-block-icons-bed-top-rotation-pickaxe-offset-cut-gems");c.setScreen(()->null);
        }
        try(var world=save.open()){
            c.waitTicks(8);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var be=(Lanterns.LanternEntity)p.level().getBlockEntity(at);check(be.deadline==deadline[0]&&be.stack().is(Lanterns.ITEM)&&be.getBlockState().getValue(Lanterns.LIT),"Actual disk save/reopen preserves placed lamp and deadline");check(Lanterns.burning(p.getInventory().getItem(1),dev.primitivesurvival.fire.LightingClock.now()),"Actual player item fuel/deadline also survive reopen");p.getInventory().setItem(0,new ItemStack(Items.IRON_PICKAXE));check(p.gameMode.destroyBlock(at),"Reusable placed lamp breaks normally");var drops=p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(2));check(drops.stream().anyMatch(e->Lanterns.is(e.getItem())&&e.getItem().get(ModComponents.LANTERN_DEADLINE)==deadline[0]),"Actual survival break retains original fuel deadline");});c.takeScreenshot("saved-lantern-reopened-and-body-recovered");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_LIGHTING_CLIENT_OK torchCards=1 requirements=3 priorities=3 nativeResultClicks=true lanternMirrors=2 partialRefill=true leftHand15=true nativeFlame=true placedLight15=true modelsBaked=true actualReopen=true dropDeadline=true");
    }
}
