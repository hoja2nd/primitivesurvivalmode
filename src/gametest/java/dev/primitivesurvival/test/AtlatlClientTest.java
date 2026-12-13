package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.client.AtlatlMotion;
import dev.primitivesurvival.metallurgy.Facilities;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class AtlatlClientTest implements FabricClientGameTest {
    private static void check(boolean value,String text){if(!value)throw new AssertionError(text);}
    @Override public void runTest(ClientGameTestContext context){
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Atlatl charge and recovery check");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();
            ArmJointChecks.verify(context);
            AxeGripChecks.verify(context);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.CREATIVE);});
            context.waitFor(c->c.player.hasInfiniteMaterials());
            context.setScreen(()->new CreativeModeInventoryScreen(Minecraft.getInstance().player,Minecraft.getInstance().level.enabledFeatures(),true));context.waitTicks(4);
            context.runOnClient(c->{
                var tab=BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse("primitive_survival:items"));
                ((FabricCreativeModeInventoryScreen)c.gui.screen()).setSelectedTab(tab);
                for(var item:List.of(Items.WOODEN_SPEAR,Items.IRON_SPEAR,Items.IRON_AXE,Items.IRON_PICKAXE,Items.GOLD_NUGGET,ModItems.ATLATL))check(tab.contains(new ItemStack(item)),"Modified vanilla/new item in mod creative tab: "+item);
                for(var item:Javelins.ITEMS.values())check(tab.contains(new ItemStack(item)),"Named javelin in creative tab");
                check(!tab.contains(new ItemStack(Items.STONE_PICKAXE)),"Retired native stone pick remains hidden");
                check(Javelins.ITEMS.keySet().equals(Set.of("wooden","fire_hardened","stone","obsidian","iron")),"Exactly the five requested variants in creative");
            });context.takeScreenshot("atlatl-creative-tab-modified-vanilla-and-five-javelins");
            context.runOnClient(c->((FabricCreativeModeInventoryScreen)c.gui.screen()).setSelectedTab(CreativeModeTabs.getDefaultTab()));context.setScreen(()->null);
            var center=new AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=p.blockPosition().above(30);center.set(at);
                for(int x=-12;x<=12;x++)for(int z=-10;z<=13;z++){p.level().setBlock(at.offset(x,0,z),Blocks.STONE.defaultBlockState(),2);for(int y=1;y<=8;y++)p.level().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}
                for(int i=0;i<2;i++){
                    var pos=at.offset(-2+i*3,1,-4);p.level().setBlock(pos,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),2);
                    if(i==1){var be=(dev.primitivesurvival.metallurgy.FacilityBlockEntity)p.level().getBlockEntity(pos);be.setItem(4,new ItemStack(Items.CLAY_BALL));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL));}
                }
                for(int x=-1;x<=1;x++)for(int y=1;y<=4;y++)p.level().setBlock(at.offset(x,y,-1),Blocks.STONE.defaultBlockState(),2);
                p.setGameMode(GameType.SURVIVAL);p.teleportTo(at.getX()+6.5,at.getY()+1,at.getZ()-8.5);p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->!c.player.hasInfiniteMaterials());context.waitTicks(15);context.getInput().lookAt(center.get().offset(0,1,-4));
            context.takeScreenshot("large-hearth-matching-brick-courses-front-side-off-and-on");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(0,new ItemStack(ModItems.STONE_PEBBLE));p.getInventory().setItem(1,new ItemStack(ModItems.CHERT_PEBBLE));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getInventory().getItem(1).is(ModItems.CHERT_PEBBLE));
            context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitTicks(3);context.takeScreenshot("distinct-chert-and-common-stone-native-icons");context.setScreen(()->null);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();int slot=2;
                for(var rock:List.of(ModItems.STONE_PEBBLE,ModItems.GRANITE_PEBBLE,ModItems.QUARTZITE_PEBBLE,ModItems.BASALT_PEBBLE,ModItems.HORNFELS_PEBBLE)){
                    var grid=new net.minecraft.world.SimpleContainer(new ItemStack(rock));
                    p.getInventory().setItem(slot++,dev.primitivesurvival.crafting.RecipeCatalog.output(dev.primitivesurvival.crafting.RecipeCatalog.all().get("primitive_survival:stone_hammer"),grid));
                }p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getInventory().getItem(6).is(ModItems.STONE_HAMMER));
            context.runOnClient(c->{int slot=2;for(var rock:List.of("stone","granite","quartzite","basalt","hornfels")){
                var stack=c.player.getInventory().getItem(slot++);
                check(rock.equals(stack.get(ModComponents.STONE_MATERIAL)),"Actual inventory packets retain the hammer head material");
                String name=net.minecraft.network.chat.Component.translatable("block."+(rock.equals("stone")?"minecraft":"primitive_survival")+"."+rock).getString();
                check(stack.getHoverName().getString().endsWith("("+name+")"),"Localized client name includes the real rock in parentheses");
            }});
            Item[] tools={ModItems.STONE_AXE,ModItems.OBSIDIAN_AXE,Items.IRON_AXE,ModItems.STONE_KNIFE,ModItems.OBSIDIAN_KNIFE,ModItems.IRON_KNIFE};
            for(var tool:tools){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(0,new ItemStack(tool));p.getInventory().setSelectedSlot(0);p.inventoryMenu.broadcastChanges();});
                context.waitFor(c->c.player.getMainHandItem().is(tool));context.waitFor(c->c.player.getItemSwapScale(1)>.999F);context.waitTicks(5);context.takeScreenshot("held-edge-down-"+BuiltInRegistries.ITEM.getKey(tool).getPath());
                if(tool==ModItems.STONE_AXE||tool==ModItems.OBSIDIAN_AXE||tool==Items.IRON_AXE){ArmJointChecks.nativeArms(context);context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"axe-natural-wood-grip-third-person-"+BuiltInRegistries.ITEM.getKey(tool).getPath());context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));}
                if(tool==ModItems.STONE_KNIFE||tool==ModItems.OBSIDIAN_KNIFE||tool==ModItems.IRON_KNIFE){ArmJointChecks.nativeArms(context);context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"knife-third-person-grip-bevel-below-spine-"+BuiltInRegistries.ITEM.getKey(tool).getPath());context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));}
            }
            for(var axe:List.of(ModItems.STONE_AXE,ModItems.OBSIDIAN_AXE,Items.IRON_AXE)){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(axe));p.inventoryMenu.broadcastChanges();});
                context.waitFor(c->c.player.getOffhandItem().is(axe)&&c.player.getMainHandItem().isEmpty());context.waitTicks(15);ArmJointChecks.nativeArms(context);context.takeScreenshot("axe-left-natural-first-person-"+BuiltInRegistries.ITEM.getKey(axe).getPath());
                context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"axe-left-natural-wood-grip-third-person-"+BuiltInRegistries.ITEM.getKey(axe).getPath());context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});
            for(var blade:List.of(Items.WOODEN_SWORD,Items.STONE_SWORD,Items.COPPER_SWORD,Items.IRON_SWORD,Items.GOLDEN_SWORD,Items.DIAMOND_SWORD,Items.NETHERITE_SWORD)){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(0,new ItemStack(blade));p.inventoryMenu.broadcastChanges();});
                context.waitFor(c->c.player.getMainHandItem().is(blade));context.waitTicks(15);ArmJointChecks.nativeArms(context);context.takeScreenshot("native-sword-first-person-vanilla-"+BuiltInRegistries.ITEM.getKey(blade).getPath());
                context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"native-sword-third-person-handle-down-"+BuiltInRegistries.ITEM.getKey(blade).getPath());context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            }
            for(var hand:InteractionHand.values())for(var entry:Javelins.ITEMS.entrySet())for(boolean loaded:new boolean[]{true,false}){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();var stack=new ItemStack(entry.getValue());
                    if(!loaded)stack.remove(DataComponents.CHARGED_PROJECTILES);
                    p.setItemInHand(hand,stack);p.inventoryMenu.broadcastChanges();});
                context.waitFor(c->c.player.getItemInHand(hand).is(entry.getValue())&&c.player.getItemInHand(hand).has(DataComponents.CHARGED_PROJECTILES)==loaded);context.waitTicks(15);
                var label=entry.getKey()+"-"+(loaded?"loaded":"empty")+"-"+hand.name().toLowerCase(Locale.ROOT);
                ArmJointChecks.javelinGrip(context,hand);context.takeScreenshot("javelin-reference-first-person-"+label);
                context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"javelin-forward-scoop-third-person-"+label);context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=center.get();p.teleportTo(at.getX()+.5,at.getY()+1,at.getZ()+9.5);
                p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Javelins.ITEMS.get("obsidian")));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getMainHandItem().is(Javelins.ITEMS.get("obsidian")));context.waitTicks(15);
            context.getInput().lookAt(center.get().offset(0,2,-1));context.waitTicks(4);
            context.takeScreenshot("atlatl-motion-first-person-idle-grip");
            context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(2);context.takeScreenshot("atlatl-motion-third-person-idle-grip");
            ArmJointChecks.profile(context,"atlatl-elbow-profile-idle-90-point-down");
            world.getServer().runOnServer(server->world.getConnection().getServerPlayer().setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE)));context.waitTicks(5);ArmJointChecks.profile(context,"atlatl-elbow-profile-armor-idle-90");
            world.getServer().runOnServer(server->world.getConnection().getServerPlayer().setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,ItemStack.EMPTY));context.waitTicks(5);
            context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            context.getInput().holdMouse(3);context.waitTicks(8);context.takeScreenshot("atlatl-motion-first-person-partial-windup");context.waitTicks(17);
            context.runOnClient(c->{check(c.player.isUsingItem(),"Actual right mouse input charges the javelin");check(AtlatlMotion.pose(c.player,c.player.getMainArm(),0).windup()>.9F,"Atlatl winds fully back");});context.takeScreenshot("atlatl-right-click-charging");
            int windowWidth=context.computeOnClient(c->c.getWindow().getScreenWidth()),windowHeight=context.computeOnClient(c->c.getWindow().getScreenHeight());
            try{
                for(var size:List.of(new int[]{640,480},new int[]{1280,550})){
                    context.runOnClient(c->c.getWindow().setWindowed(size[0],size[1]));context.waitTicks(4);
                    context.takeScreenshot("atlatl-fixed-screen-edge-charging-"+size[0]+"x"+size[1]);
                }
            }finally{context.runOnClient(c->c.getWindow().setWindowed(windowWidth,windowHeight));context.waitTicks(4);}
            context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(2);context.takeScreenshot("atlatl-motion-third-person-windup");
            ArmJointChecks.profile(context,"atlatl-elbow-profile-windup-125");
            context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            context.getInput().releaseMouse(3);
            context.waitFor(c->AtlatlMotion.pose(c.player,c.player.getMainArm(),0).throwing());context.waitTicks(2);
            context.runOnClient(c->check(AtlatlMotion.pose(c.player,c.player.getMainArm(),0).stroke()>.3F,"Confirmed shot drives the forward stroke"));
            context.takeScreenshot("atlatl-motion-first-person-forward-stroke");
            world.getServer().waitFor(server->Javelins.payload(world.getConnection().getServerPlayer().getMainHandItem()).isEmpty());
            world.getServer().waitFor(server->!server.overworld().getEntitiesOfClass(JavelinEntity.class,new net.minecraft.world.phys.AABB(center.get()).inflate(20)).stream().filter(JavelinEntity::lodged).toList().isEmpty());
            context.waitFor(c->!c.player.getMainHandItem().has(DataComponents.CHARGED_PROJECTILES));context.waitTicks(10);
            ArmJointChecks.javelinGrip(context,InteractionHand.MAIN_HAND);context.takeScreenshot("atlatl-empty-in-hand-with-lodged-projectile");
            context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"javelin-actually-fired-upright-spoon");context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitTicks(4);context.takeScreenshot("atlatl-empty-inventory-icon");context.setScreen(()->null);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var dart=server.overworld().getEntitiesOfClass(JavelinEntity.class,new net.minecraft.world.phys.AABB(center.get()).inflate(20)).getFirst();
                p.teleportTo(dart.getX(),dart.getY()-.6,dart.getZ()+.3);});
            world.getServer().waitFor(server->!Javelins.payload(world.getConnection().getServerPlayer().getMainHandItem()).isEmpty());
            context.waitFor(c->c.player.getMainHandItem().has(DataComponents.CHARGED_PROJECTILES));
            context.setScreen(()->new InventoryScreen(Minecraft.getInstance().player));context.waitTicks(4);context.takeScreenshot("atlatl-recovered-loaded-icon");context.setScreen(()->null);
            // A release below the minimum charge must settle without a throw animation or consuming the spear.
            context.waitTicks(14);context.getInput().holdMouse(3);context.waitTicks(1);context.getInput().releaseMouse(3);context.waitTicks(8);
            context.runOnClient(c->{var motion=AtlatlMotion.pose(c.player,c.player.getMainArm(),0);check(c.player.getMainHandItem().has(DataComponents.CHARGED_PROJECTILES),"Cancelled short charge retains spear");check(!motion.throwing()&&motion.stroke()==0&&motion.windup()==0,"Cancelled charge settles without forward stroke");});
            // Left arm uses the same handle pivot and one-hand windup. The free main hand stays empty.
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=center.get();p.teleportTo(at.getX()+.5,at.getY()+1,at.getZ()+9.5);p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Javelins.ITEMS.get("iron")));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getOffhandItem().is(Javelins.ITEMS.get("iron")));context.waitTicks(15);context.getInput().lookAt(center.get().offset(0,2,-1));
            context.takeScreenshot("atlatl-motion-first-person-left-idle-grip");context.getInput().holdMouse(3);context.waitTicks(25);
            context.runOnClient(c->{check(c.player.getUsedItemHand()==InteractionHand.OFF_HAND,"Offhand charges with real input");check(AtlatlMotion.pose(c.player,c.player.getMainArm().getOpposite(),0).windup()>.9F,"Left arm fully winds back");});context.takeScreenshot("atlatl-motion-first-person-left-windup");
            context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(2);context.takeScreenshot("atlatl-motion-third-person-left-windup");context.getInput().releaseMouse(3);
            context.waitFor(c->AtlatlMotion.pose(c.player,c.player.getMainArm().getOpposite(),0).throwing());context.waitTicks(2);context.takeScreenshot("atlatl-motion-third-person-left-forward-stroke");
            context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));context.waitTicks(14);
            context.runOnClient(c->{var motion=AtlatlMotion.pose(c.player,c.player.getMainArm().getOpposite(),0);check(!motion.throwing()&&motion.windup()==0&&motion.stroke()==0,"Left arm returns to its grip after throwing");});
            context.takeScreenshot("atlatl-motion-first-person-left-empty-grip");
            for(var knife:List.of(ModItems.IRON_KNIFE,Items.IRON_SWORD)){
                world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(knife));p.inventoryMenu.broadcastChanges();});
                context.waitFor(c->c.player.getOffhandItem().is(knife));context.waitTicks(15);ArmJointChecks.nativeArms(context);context.takeScreenshot("knife-left-first-person-vanilla-"+BuiltInRegistries.ITEM.getKey(knife).getPath());
                context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"knife-left-third-person-handle-down-"+BuiltInRegistries.ITEM.getKey(knife).getPath());context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            }
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.ATLATL));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getMainHandItem().is(ModItems.ATLATL)&&c.player.getOffhandItem().isEmpty());context.waitTicks(15);ArmJointChecks.nativeArms(context);context.takeScreenshot("standalone-atlatl-first-person-native-no-elbow");
            context.runOnClient(c->c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));context.waitTicks(1);ArmJointChecks.profile(context,"standalone-atlatl-third-person-native-no-elbow");context.runOnClient(c->c.options.setCameraType(CameraType.FIRST_PERSON));
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getMainHandItem().isEmpty()&&c.player.getOffhandItem().isEmpty());context.waitTicks(15);
            context.takeScreenshot("first-person-empty-hand-rolled-face-right");
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_ATLATL_CLIENT creativeVanilla=5 variants=5 actualMouseChargeRelease=true lodged=true physicalPickup=true emptyAndLoadedModels=true heldTools=6 gripJavelinStates=20 firstPersonReferenceGrip=true emptyFirstPersonSeparate=true forwardScoop=true separateEmptyThirdPerson=true firstAndThirdPerson=true leftAndRight=true windupStrokeReturn=true cancellation=true knifeNativeArms=12 standaloneAtlatlNativeArms=true");
        }
    }
}
