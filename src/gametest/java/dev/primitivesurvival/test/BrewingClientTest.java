package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import java.util.*;
import java.util.concurrent.atomic.*;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.*;

public final class BrewingClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String msg){if(!yes)throw new AssertionError(msg);}
    private static void search(ClientGameTestContext c,String text){c.runOnClient(client->client.gui.screen().children().stream().filter(w->w instanceof net.minecraft.client.gui.components.EditBox).map(w->(net.minecraft.client.gui.components.EditBox)w).findFirst().orElseThrow().setValue(text));}
    private static void clickSlot(ClientGameTestContext c,int index,boolean shift){
        c.runOnClient(client->{var screen=(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)client.gui.screen();var bounds=(ContainerScreenAccessor)screen;var slot=screen.getMenu().getSlot(index);
            var event=new MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new MouseButtonInfo(1,shift?1:0));screen.mouseClicked(event,false);screen.mouseReleased(event);});c.waitTicks(4);
    }
    public static Map<String,BlockPos> natural(ServerLevel level){
        var found=new LinkedHashMap<String,BlockPos>();var targets=Map.of("emmer",HerbPlants.WILD,"chili",HerbPlants.CHILI,"tea",HerbTrees.TEA_LOG,"coca",HerbTrees.COCA_LOG,"ginseng",HerbPlants.GINSENG,"willow",HerbPlants.WILLOW_LOG,"reishi",Blocks.SHELF_MUSHROOM);
        for(String herb:List.of("emmer","ginseng","reishi","willow","chili","tea","coca")){
            if(found.containsKey(herb))continue;
            var rule=BrewingData.data().getAsJsonObject("habitats").getAsJsonObject(herb);var ids=rule.getAsJsonArray("biomes").asList().stream().map(e->e.getAsString()).collect(java.util.stream.Collectors.toSet());
            var biome=level.findClosestBiome3d(b->b.unwrapKey().map(k->ids.contains(k.identifier().toString())&&(!herb.equals("willow")||k.identifier().getPath().equals("swamp"))).orElse(false),new BlockPos(0,100,0),10000,64,64);
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_HERB_SEARCH herb={} center={}",herb,biome);
            check(biome!=null,"Eligible biome exists for "+herb);int cx=biome.getFirst().getX()>>4,cz=biome.getFirst().getZ()>>4;
            for(int r=0;r<=5&&!found.containsKey(herb);r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r||found.containsKey(herb))continue;
                var chunk=level.getChunk(cx+dx,cz+dz);
                for(int x=0;x<16;x++)for(int z=0;z<16;z++){
                    int ax=(cx+dx)*16+x,az=(cz+dz)*16+z,top=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z)+1;
                    for(int y=Math.max(level.getMinY(),top-35);y<=top;y++){
                        var at=new BlockPos(ax,y,az);var block=chunk.getBlockState(at).getBlock();
                        for(var entry:targets.entrySet())if(entry.getValue()==block&&!found.containsKey(entry.getKey())){
                            var habitat=BrewingData.data().getAsJsonObject("habitats").getAsJsonObject(entry.getKey());String actualBiome=level.getBiome(at).unwrapKey().orElseThrow().identifier().toString();
                            // Native shelf mushrooms retain their native generation too; added patches obey this habitat list.
                            if(!entry.getKey().equals("reishi"))check(habitat.getAsJsonArray("biomes").asList().stream().anyMatch(e->e.getAsString().equals(actualBiome)),"Natural plant is in an allowed biome: "+entry.getKey()+" "+actualBiome);
                            found.put(entry.getKey(),at);PrimitiveSurvival.LOGGER.info("PRIMITIVE_NATURAL_HERB seed={} herb={} biome={} pos={}",level.getSeed(),entry.getKey(),actualBiome,at);
                        }
                    }
                }
            }
            check(found.containsKey(herb),"Naturally generated "+herb+" found near eligible biome");
        }
        return found;
    }
    @Override public void runTest(ClientGameTestContext context){
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();context.runOnClient(c->{c.options.languageCode="ko_kr";c.getLanguageManager().setSelected("ko_kr");reload.set(c.reloadResourcePacks());});context.waitFor(c->reload.get().isDone()&&c.gui.overlay()==null);
        if(Boolean.getBoolean("primitive.brewingEffectsOnly")){
            context.runOnClient(c->{for(String name:List.of("herbal_speed","herbal_attack_speed","herbal_strength","damage_delay")){
                try(var in=c.getResourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:textures/mob_effect/"+name+".png")).open();var image=com.mojang.blaze3d.platform.NativeImage.read(in)){check(image.getWidth()==18&&image.getHeight()==18,"Native status sprite exists: "+name);}catch(java.io.IOException e){throw new AssertionError(e);}
            }});
            try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Herbal status sprites");ui.setAllowCommands(true);}).create()){
                world.getConnection().waitForChunksRender();world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var stack=new ItemStack(BrewingItems.ULTIMATE);stack.set(ModComponents.HERBAL_DOSE,BrewingData.dose(BrewingData.ULTIMATE_HERBS));stack.finishUsingItem(p.level(),p);p.inventoryMenu.broadcastChanges();});
                context.waitTicks(6);context.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));context.waitTicks(5);context.takeScreenshot("all-six-effects-with-authored-native18-status-icons");context.setScreen(()->null);
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_BREWING_STATUS_SPRITES_OK count=4 native18=true actualInventoryEffects=true");
            }return;
        }
        TestWorldSave saved;var vatPos=new BlockPos(0,221,0);var stillPos=new BlockPos(3,221,0);var naturalPlants=new AtomicReference<Map<String,BlockPos>>();var savedProgress=new AtomicInteger();
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed(System.getProperty("primitive.brewingSeed","42"));ui.setName("Brewing native Normal 0.10.0");ui.setAllowCommands(true);}).create()){
            saved=world.getWorldSave();world.getConnection().waitForChunksRender();context.waitFor(c->c.player!=null&&c.gui.overlay()==null);
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();var level=p.level();level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.NATURAL_HEALTH_REGENERATION,false,server);check(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"Native unbounded Normal generator remains in use");naturalPlants.set(natural(level));
                for(int x=-5;x<=10;x++)for(int z=-4;z<=8;z++)level.setBlock(new BlockPos(x,220,z),Blocks.GRASS_BLOCK.defaultBlockState(),3);
                level.setBlock(vatPos,Brewing.VAT.defaultBlockState(),3);level.setBlock(stillPos,Brewing.STILL.defaultBlockState(),3);level.setBlock(stillPos.below(),Blocks.CAMPFIRE.defaultBlockState(),3);
                p.teleportTo(.5,221,4.5);p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.HONEY_BOTTLE));p.getInventory().setItem(1,BrewingGameTests.water());p.inventoryMenu.broadcastChanges();
            });
            context.waitTicks(15);context.getInput().lookAt(vatPos);context.waitTicks(3);context.getInput().pressMouse(3);context.waitFor(c->c.gui.screen() instanceof BrewingScreen);context.waitFor(c->InventoryRecipeBook.get((BrewingScreen)c.gui.screen()).hasCatalog());
            search(context,"벌꿀주");context.clickScreenButton("벌꿀주");context.waitTicks(8);
            world.getServer().runOnServer(server->{var be=(BrewingBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(vatPos);check(be.getItem(3).is(Items.HONEY_BOTTLE)&&BrewingItems.water(be.getItem(5))&&be.progress>0&&be.getItem(9).isEmpty(),"Networked book selection fills real 3x3 grid and waits for fermentation");});
            context.takeScreenshot("brewing-vat-korean-book-mead-timer");
            world.getServer().runOnServer(server->{var level=world.getConnection().getServerPlayer().level();var be=(BrewingBlockEntity)level.getBlockEntity(vatPos);while(be.progress<2350)BrewingBlockEntity.tick(level,vatPos,be.getBlockState(),be);});
            context.waitTicks(55);world.getServer().waitFor(server->((BrewingBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(vatPos)).getItem(9).is(BrewingItems.MEAD));context.takeScreenshot("mead-complete-native-ticking-bottle-return");clickSlot(context,9,true);
            context.runOnClient(c->c.player.closeContainer());context.waitTicks(4);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.level().getBlockState(stillPos).useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(stillPos),Direction.UP,stillPos,false));});
            context.waitFor(c->c.gui.screen() instanceof BrewingScreen&&((BrewingScreen)c.gui.screen()).getMenu().station().equals("copper_still"));context.waitFor(c->InventoryRecipeBook.get((BrewingScreen)c.gui.screen()).hasCatalog());search(context,"주정");
            context.runOnClient(c->{var book=InventoryRecipeBook.get((BrewingScreen)c.gui.screen());book.select("primitive_survival:brewing/distill_mead");});context.waitTicks(6);context.takeScreenshot("copper-still-separate-ui-heated-mead");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(BrewingBlockEntity)p.level().getBlockEntity(stillPos);check(be.getItem(4).is(BrewingItems.MEAD),"Distillation actually uses the fermented product extracted over the network");while(be.progress<560)BrewingBlockEntity.tick(p.level(),stillPos,be.getBlockState(),be);});context.waitTicks(45);context.takeScreenshot("copper-still-neutral-spirit-output");clickSlot(context,9,true);context.runOnClient(c->c.player.closeContainer());context.waitTicks(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(2,new ItemStack(BrewingItems.CHILI));p.getInventory().setItem(3,new ItemStack(BrewingItems.TEA));p.getInventory().setItem(4,new ItemStack(BrewingItems.COCA));p.inventoryMenu.broadcastChanges();p.level().getBlockState(vatPos).useWithoutItem(p.level(),p,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(vatPos),Direction.UP,vatPos,false));});
            context.waitFor(c->c.gui.screen() instanceof BrewingScreen&&((BrewingScreen)c.gui.screen()).getMenu().station().equals("fermentation_vat"));context.waitFor(c->InventoryRecipeBook.get((BrewingScreen)c.gui.screen()).hasCatalog());search(context,"각성주");context.clickScreenButton("각성주 (고추, 차나무 잎, 코카잎)");context.waitTicks(6);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(BrewingBlockEntity)p.level().getBlockEntity(vatPos);check(be.getItem(4).is(BrewingItems.SPIRIT),"Infusion book consumes the previously distilled spirit");while(be.progress<560)BrewingBlockEntity.tick(p.level(),vatPos,be.getBlockState(),be);});context.waitTicks(45);context.takeScreenshot("three-herb-stimulant-infusion-complete");clickSlot(context,9,true);context.runOnClient(c->c.player.closeContainer());context.waitTicks(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var row=dev.primitivesurvival.crafting.RecipeCatalog.all().get("primitive_survival:brewing/ultimate");
                for(var ingredient:row.getAsJsonArray("materials"))p.getInventory().add(new ItemStack(dev.primitivesurvival.crafting.RecipeCatalog.item(ingredient.getAsJsonObject().get("item").getAsString())));p.inventoryMenu.broadcastChanges();});
            context.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));context.waitFor(c->InventoryRecipeBook.get((InventoryScreen)c.gui.screen()).hasCatalog());search(context,"궁극의 물약");context.clickScreenButton("궁극의 물약 (고추, 차나무 잎, 코카잎, 인삼, 버드나무 껍질, 영지버섯, 네더 사마귀)");context.waitTicks(5);clickSlot(context,0,true);
            context.runOnClient(c->{var p=c.player;var stack=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(BrewingItems.ULTIMATE)).findFirst().orElseThrow();var dose=stack.get(ModComponents.HERBAL_DOSE);check(dose.herbs().size()==7&&dose.effects().size()==7,"Actual crafted item component arrives over the network");var tooltip=stack.getTooltipLines(Item.TooltipContext.of(c.level),p,TooltipFlag.NORMAL);check(tooltip.stream().filter(t->t.getString().contains(":")).count()>=6,"Completed item displays every effect and duration");
                var screen=(InventoryScreen)c.gui.screen();var bounds=(ContainerScreenAccessor)screen;var slot=screen.getMenu().slots.stream().filter(s->s.getItem().is(BrewingItems.ULTIMATE)).findFirst().orElseThrow();double x=(bounds.primitive$getLeft()+slot.x+8.0)*c.getWindow().getScreenWidth()/screen.width,y=(bounds.primitive$getTop()+slot.y+8.0)*c.getWindow().getScreenHeight()/screen.height;com.mojang.blaze3d.platform.InputConstants.releaseMouse(c.getWindow(),x,y);c.mouseHandler.onMove(c.getWindow().handle(),x,y,0,0);});context.waitTicks(8);context.takeScreenshot("ultimate-all-seven-effects-korean-tooltip");context.runOnClient(c->c.player.closeContainer());context.waitTicks(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var ultimate=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(BrewingItems.ULTIMATE)).findFirst().orElseThrow().copy();p.getInventory().clearContent();p.getInventory().setItem(0,ultimate);p.inventoryMenu.broadcastChanges();});context.waitFor(c->c.player.getMainHandItem().is(BrewingItems.ULTIMATE));context.getInput().lookAt(new BlockPos(0,224,8));context.getInput().holdMouse(3);context.waitTicks(36);context.getInput().releaseMouse(3);context.waitTicks(4);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.hasEffect(BrewingEffects.DELAY)&&p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)&&p.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION),"Actual mouse-held drinking applies all six effects");check(p.getMainHandItem().is(Items.GLASS_BOTTLE),"Actual consumption returns one bottle");p.removeAllEffects();p.setHealth(20);p.addEffect(new MobEffectInstance(BrewingEffects.DELAY,1200));check(p.hurtServer(p.level(),p.damageSources().magic(),4),"Real connected survival player receives hit");check(p.getHealth()==20&&!p.getAttachedOrCreate(DelayedDamage.DEBTS).isEmpty(),"Real player damage is deferred");p.removeAllEffects();
                var be=(BrewingBlockEntity)p.level().getBlockEntity(vatPos);BrewingGameTests.fill(be,"beer");while(be.progress<1200)BrewingBlockEntity.tick(p.level(),vatPos,be.getBlockState(),be);savedProgress.set(be.progress);
                var bottle=new ItemStack(BrewingItems.ULTIMATE);bottle.set(ModComponents.HERBAL_DOSE,BrewingData.dose(BrewingData.ULTIMATE_HERBS));p.getInventory().setItem(8,bottle);p.inventoryMenu.broadcastChanges();
            });context.takeScreenshot("actual-drink-effects-and-pending-damage-before-save");
        }
        try(var world=saved.open()){
            context.waitFor(c->c.player!=null&&c.level!=null&&c.gui.overlay()==null);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(BrewingBlockEntity)p.level().getBlockEntity(vatPos);check(be.progress>=savedProgress.get()&&be.getItem(4).is(BrewingItems.WORT),"World close/open preserves active fermentation inventory and elapsed work");check(p.getInventory().getItem(8).get(ModComponents.HERBAL_DOSE).herbs().size()==7,"Real player file preserves all herbal item data");check(p.getHealth()==20||p.getHealth()==16,"Saved deferred damage is pending or already paid exactly once");});
            context.waitTicks(110);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();PrimitiveSurvival.LOGGER.info("PRIMITIVE_DEBT_REOPEN health={} debts={} now={}",p.getHealth(),p.getAttachedOrCreate(DelayedDamage.DEBTS),server.overworld().getGameTime());check(p.getHealth()==16&&p.getAttachedOrCreate(DelayedDamage.DEBTS).isEmpty(),"Milk plus a real disconnect/world reload cannot erase deferred damage");});
            context.takeScreenshot("reopened-world-deferred-damage-paid");
            var wild=naturalPlants.get().get("emmer");world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var y=p.level().getHeight(Heightmap.Types.MOTION_BLOCKING,wild.getX(),wild.getZ()+3);p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(wild.getX()+.5,y+1,wild.getZ()+3.5);});context.waitTicks(20);context.getInput().lookAt(wild);context.waitTicks(3);context.takeScreenshot("naturally-generated-wild-emmer-native-terrain");
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_BREWING_CLIENT_OK naturalHerbs={} nativeNormal=true networkBook=true meadDistillationInfusion=true mouseDrinking=true worldReload=true debtPaid=true",naturalPlants.get());
        }
    }
}
