package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.world.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class LandscapeClientTest implements FabricClientGameTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext context){
        context.runOnClient(c->{for(var source:net.minecraft.sounds.SoundSource.values())check(c.options.getFinalSoundSourceVolume(source)==0.0F,"Automated game audio is muted: "+source);PrimitiveSurvival.LOGGER.info("PRIMITIVE_TEST_AUDIO muted; saved master volume={}",c.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER));});
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();context.runOnClient(c->{c.options.languageCode="ko_kr";c.getLanguageManager().setSelected("ko_kr");reload.set(c.reloadResourcePacks());});context.waitFor(c->reload.get().isDone()&&c.gui.overlay()==null);
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Landscape visual revision");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();var center=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                p.getInventory().setItem(0,new ItemStack(Items.OAK_PLANKS,6));p.getInventory().setItem(1,new ItemStack(ModItems.METAL_NAIL,4));p.getInventory().setItem(2,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(3,new ItemStack(ModItems.GRANITE_PEBBLE));RecipeKnowledge.discover(p);p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();
            });
            context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitFor(c->InventoryRecipeBook.get((InventoryScreen)c.gui.screen()).hasCatalog());
            context.runOnClient(c->InventoryRecipeBook.get((InventoryScreen)c.gui.screen()).select("primitive_survival:oak_door"));context.waitTicks(10);context.takeScreenshot("korean-unavailable-door-ghost-layout-missing-tools");
            context.runOnClient(c->{var s=(InventoryScreen)c.gui.screen();check(c.player.inventoryMenu.getCraftSlots().isEmpty(),"Ghosts never become actual material stacks");var slot=c.player.inventoryMenu.getInputGridSlots().getFirst();var b=(ContainerScreenAccessor)s;var event=new net.minecraft.client.input.MouseButtonEvent(b.primitive$getLeft()+slot.x+8,b.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,0));s.mouseClicked(event,false);s.mouseReleased(event);});
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();check(p.inventoryMenu.getCarried().isEmpty()&&p.inventoryMenu.getCraftSlots().isEmpty(),"Clicking a ghost cannot duplicate items");p.getInventory().setItem(2,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(3,new ItemStack(ModItems.GRANITE_PEBBLE));p.inventoryMenu.broadcastChanges();});
            context.waitTicks(25);context.takeScreenshot("korean-ghost-materials-with-tools-present");
            context.runOnClient(c->{for(var item:BuiltInRegistries.ITEM)if(BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("primitive_survival"))check(!item.getDefaultInstance().getHoverName().getString().contains("primitive_survival"),"Every registered mod item has a localized Korean name: "+item);});
            context.setScreen(()->null);world.getServer().runOnServer(server->server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),"gamemode creative "+world.getConnection().getServerPlayer().getName().getString()));
            context.waitFor(c->c.player.hasInfiniteMaterials());context.setScreen(()->new CreativeModeInventoryScreen(Minecraft.getInstance().player,Minecraft.getInstance().player.connection.enabledFeatures(),false));
            context.runOnClient(c->{var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("primitive_survival:items"));check(tab.shouldDisplay(),"Mod tab is visible after a survival-to-creative command");check(((FabricCreativeModeInventoryScreen)c.gui.screen()).setSelectedTab(tab),"Mod tab is selectable on its actual Fabric page");check(tab.contains(new ItemStack(ModItems.STONE_HAMMER))&&tab.contains(new ItemStack(Pines.LOG)),"Tools and block items are both included");for(var t:CreativeModeTabs.allTabs())for(var stack:t.getDisplayItems())check(!VanillaReplacements.removed(stack.getItem()),"Duplicate vanilla items are absent from every creative tab");});
            context.waitTicks(5);context.takeScreenshot("korean-primitive-creative-tab-after-command");context.setScreen(()->null);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                Item[] items={ModItems.QUARTZITE_FLAKE,ModItems.HORNFELS_FLAKE,ModItems.OBSIDIAN_FLAKE,ModItems.STONE_SPEAR,ModItems.OBSIDIAN_KNIFE,ModItems.OBSIDIAN_AXE,ModItems.OBSIDIAN_SPEAR,ModItems.PRIMITIVE_SHIELD,dev.primitivesurvival.equipment.FiberBed.ITEM,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[3].asItem(),dev.primitivesurvival.metallurgy.Facilities.BLOCKS[4].asItem(),ModItems.UNLIT_TORCH,Items.IRON_PICKAXE,Items.IRON_AXE,ModItems.IRON_PICKAXE_HEAD,ModItems.IRON_AXE_HEAD,ModItems.IRON_KNIFE_BLADE,ModItems.IRON_HAMMER_HEAD};
                for(int i=0;i<items.length;i++)p.getInventory().setItem(9+i,new ItemStack(items[i]));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->!c.player.hasInfiniteMaterials());context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitTicks(10);context.takeScreenshot("new-items-native32-korean-icons");context.setScreen(()->null);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=p.blockPosition().above(20);center.set(at);
                for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++){p.level().setBlock(at.offset(x,0,z),Blocks.STONE.defaultBlockState(),2);for(int y=1;y<8;y++)p.level().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                for(int y=1;y<=4;y++)p.level().setBlock(at.offset(0,y,0),Pines.LOG.defaultBlockState(),3);
                p.level().setBlock(at.above(2),Pines.LOG.defaultBlockState().setValue(Pines.PineLog.RESIN_LEVEL,3),3);
                for(int i=0;i<3;i++){var sheep=EntityTypes.SHEEP.create(p.level(),EntitySpawnReason.COMMAND);sheep.setColor(i==0?DyeColor.BLACK:i==1?DyeColor.PINK:DyeColor.BROWN);sheep.setPos(Vec3.atCenterOf(at.offset(-4+i*3,1,3)));var body=Carcasses.create(p.level(),sheep);if(i==2)body.removeItem(1,2);}
                p.setGameMode(GameType.SPECTATOR);p.teleportTo(at.getX()+4.5,at.getY()+2.5,at.getZ()+5.5);
            });context.waitTicks(20);context.getInput().lookAt(center.get().above(2));context.takeScreenshot("resin-front-and-solid-side-on-pine");
            context.getInput().lookAt(center.get().offset(0,1,3));context.takeScreenshot("colored-and-sheared-sheep-carcasses");
            context.runOnClient(c->{for(var body:c.level.getEntitiesOfClass(CarcassEntity.class,new AABB(center.get()).inflate(12))){var sheep=(Sheep)body.clientVisual();check(sheep.getColor()==body.woolColor()&&sheep.isSheared()==body.sheared(),"Actual client renderer receives fleece color and shearing flags");}});
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var level=p.level();var at=center.get();
                for(var body:level.getEntitiesOfClass(CarcassEntity.class,new AABB(at).inflate(12)))body.discard();
                String[] climates={"cold","temperate","warm"};
                for(int row=0;row<3;row++)for(int column=0;column<3;column++){
                    var id=Identifier.parse("minecraft:"+climates[column]);net.minecraft.world.entity.animal.Animal animal;
                    if(row==0){animal=EntityTypes.COW.create(level,EntitySpawnReason.COMMAND);animal.setComponent(net.minecraft.core.component.DataComponents.COW_VARIANT,level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.COW_VARIANT).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.COW_VARIANT,id)));}
                    else if(row==1){animal=EntityTypes.PIG.create(level,EntitySpawnReason.COMMAND);animal.setComponent(net.minecraft.core.component.DataComponents.PIG_VARIANT,level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PIG_VARIANT).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.PIG_VARIANT,id)));}
                    else{animal=EntityTypes.CHICKEN.create(level,EntitySpawnReason.COMMAND);animal.setComponent(net.minecraft.core.component.DataComponents.CHICKEN_VARIANT,level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.CHICKEN_VARIANT).getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CHICKEN_VARIANT,id)));}
                    animal.setPos(Vec3.atCenterOf(at.offset(-5+column*5,1,-5+row*5)));var body=Carcasses.create(level,animal);body.setCustomName(net.minecraft.network.chat.Component.literal(climates[column]));
                }
                p.teleportTo(at.getX()+13.5,at.getY()+14,at.getZ()+15.5);
            });context.waitTicks(15);context.getInput().lookAt(center.get().above());context.waitTicks(3);
            context.runOnClient(c->{int seen=0;for(var body:c.level.getEntitiesOfClass(CarcassEntity.class,new AABB(center.get()).inflate(12))){
                var visual=body.clientVisual();net.minecraft.core.Holder<?> variant;
                if(visual instanceof net.minecraft.world.entity.animal.cow.Cow cow)variant=cow.getVariant();
                else if(visual instanceof net.minecraft.world.entity.animal.pig.Pig pig)variant=pig.getVariant();
                else if(visual instanceof net.minecraft.world.entity.animal.chicken.Chicken chicken)variant=chicken.getVariant();else continue;
                check(variant.unwrapKey().orElseThrow().identifier().getPath().equals(body.getCustomName().getString()),"Actual climate carcass client keeps its original variant");seen++;
            }check(seen==9,"All nine cold/temperate/warm cow, pig and chicken carcasses synchronize");});context.takeScreenshot("climate-variants-cow-pig-chicken-carcasses");
        }
    }
}
