package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.entities.Wildlife;
import dev.primitivesurvival.world.Pines;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
public final class RevisionClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        context.runOnClient(c->{c.options.languageCode="en_us";c.getLanguageManager().setSelected("en_us");reload.set(c.reloadResourcePacks());});
        context.waitFor(c->reload.get().isDone()&&c.gui.overlay()==null);
        try(var world=context.worldBuilder().adjustSettings(ui->{ui.setName("Torch Shield and Book Integration");ui.setAllowCommands(true);}).create()) {
            world.getConnection().waitForChunksRender();var origin=new java.util.concurrent.atomic.AtomicReference<BlockPos>();
            world.getServer().runOnServer(server->{
                var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                var at=p.blockPosition().above(4);origin.set(at);var level=p.level();
                for(int x=-6;x<=6;x++)for(int y=0;y<=6;y++)for(int z=-6;z<=6;z++)level.setBlock(at.offset(x,y,z),
                    (Math.abs(x)==6||Math.abs(z)==6||y==0||y==6||x==3)?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
                p.teleportTo(at.getX()+.5,at.getY()+1,at.getZ()+.5);p.setYRot(90);p.setXRot(0);p.inventoryMenu.broadcastChanges();
            });
            context.waitFor(c->c.player.blockPosition().distSqr(origin.get().above())<2);
            context.waitTicks(30);
            context.waitFor(c->c.level.getBrightness(LightLayer.BLOCK,origin.get().above(2))==0);
            context.takeScreenshot("torch-room-unlit");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.TORCH));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.level.getBrightness(LightLayer.BLOCK,origin.get().above(2))>=12);
            context.runOnClient(c->{if(c.level.getBrightness(LightLayer.BLOCK,origin.get().offset(4,2,0))!=0)throw new AssertionError("Held light must respect the stone divider");});
            context.takeScreenshot("vanilla-torch-held-light");
            var lastLight=new int[7];var movementChanges=new java.util.concurrent.atomic.AtomicInteger();
            for(int step=0;step<=30;step++){
                final int sample=step;
                context.runOnClient(c->{
                    c.player.setPos(origin.get().getX()-2.8+sample*.1,origin.get().getY()+1,origin.get().getZ()+.5);
                    DynamicTorchLights.tick(c);c.level.getLightEngine().runLightUpdates();
                    int changes=0;
                    for(int x=-4;x<=2;x++){
                        int light=c.level.getBrightness(LightLayer.BLOCK,origin.get().offset(x,2,0));
                        if(sample>0){if(Math.abs(light-lastLight[x+4])>1)throw new AssertionError("Moving torch must change native brightness gradually");if(light!=lastLight[x+4])changes++;}
                        lastLight[x+4]=light;
                    }
                    if(changes>0)movementChanges.incrementAndGet();
                    if(c.level.getBrightness(LightLayer.BLOCK,origin.get().offset(4,2,0))!=0)throw new AssertionError("Moving emitters cannot cross the divider");
                    DynamicTorchLights.tick(c);
                    if(c.level.getLightEngine().hasLightWork())throw new AssertionError("Stationary emitters must not queue repeated light rebuilds");
                });
            }
            if(movementChanges.get()<6)throw new AssertionError("Sub-block torch motion must refresh more often than the old five-tick/block snap");
            context.runOnClient(c->{
                c.player.setPos(origin.get().getX()+.5,origin.get().getY()+1,origin.get().getZ()+.5);
                c.player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);DynamicTorchLights.tick(c);c.level.getLightEngine().runLightUpdates();
                if(c.level.getBrightness(LightLayer.BLOCK,origin.get().above(2))!=0)throw new AssertionError("Removing a moving torch clears old light immediately");
            });
            context.takeScreenshot("torch-moving-light-removed");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.OAK_PLANKS,8));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Torches.ITEM));ArmShield.set(p,new ItemStack(Items.SHIELD));p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->ArmShield.equipped(c.player)&&c.player.getOffhandItem().is(Torches.ITEM)&&c.level.getBrightness(LightLayer.BLOCK,origin.get().above(2))>=12);
            context.getInput().lookAt(origin.get().offset(-2,0,0));context.getInput().holdMouse(3);context.waitTicks(15);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();
                if(!p.isBlocking()||!p.getOffhandItem().is(Torches.ITEM)||p.getMainHandItem().getCount()!=8)throw new AssertionError("Right-click must block while preserving the real torch hand and preventing block placement");
                var attacker=net.minecraft.world.entity.EntityTypes.ZOMBIE.create(p.level(),EntitySpawnReason.COMMAND);attacker.setPos(p.position().add(p.getLookAngle().scale(2)));
                float health=p.getHealth();p.hurtServer(p.level(),p.damageSources().mobAttack(attacker),6);
                if(p.getHealth()!=health||ArmShield.get(p).getDamageValue()==0||!p.getOffhandItem().is(Torches.ITEM))throw new AssertionError("Actual frontal damage must wear only the attached shield");
            });
            context.takeScreenshot("offhand-torch-with-arm-shield-blocking");context.getInput().releaseMouse(3);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getOffhandItem().set(ModComponents.TORCH_DEADLINE,dev.primitivesurvival.fire.LightingClock.now()-1);p.inventoryMenu.broadcastChanges();});
            context.waitFor(c->c.player.getOffhandItem().is(ModItems.KINDLING)&&c.level.getBrightness(LightLayer.BLOCK,origin.get().above(2))==0);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();
                p.getInventory().setItem(1,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(2,new ItemStack(ModItems.RESIN,2));p.getInventory().setItem(3,new ItemStack(Items.OAK_LOG,2));p.getInventory().setItem(4,new ItemStack(ModItems.GRANITE_PEBBLE));
                p.inventoryMenu.broadcastChanges();
            });
            context.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
            context.waitFor(c->InventoryRecipeBook.get((InventoryScreen)c.gui.screen()).hasCatalog());
            context.runOnClient(c->{if(dev.primitivesurvival.crafting.RecipeCatalog.all().values().stream().anyMatch(row->row.has("operation")&&row.get("operation").getAsString().equals("resin_coat")))throw new AssertionError("Retired resin recipes absent");});context.takeScreenshot("book-without-retired-resin-coating");
            context.setScreen(()->null);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();ArmShield.set(p,ItemStack.EMPTY);p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
                // The new animal and its fallen renderer must both load in an actual client.
                var deer=Wildlife.TYPES.get("deer").create(p.level(),EntitySpawnReason.COMMAND);deer.setPos(p.position().add(-2,0,1));deer.setNoAi(true);p.level().addFreshEntity(deer);deer.hurtServer(p.level(),deer.damageSources().genericKill(),1000);
                p.level().setBlock(origin.get().offset(-3,2,0),Blocks.TORCH.defaultBlockState(),3);
            });
            context.waitTicks(60);context.getInput().lookAt(origin.get().offset(-2,1,1));context.takeScreenshot("deer-carcass-renderer");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var body=p.level().getEntitiesOfClass(CarcassEntity.class,p.getBoundingBox().inflate(4)).getFirst();body.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
                if(p.containerMenu!=p.inventoryMenu)throw new AssertionError("No knife must prevent carcass opening");
                dev.primitivesurvival.storage.MaterialPouch.get(p).setItem(0,new ItemStack(ModItems.STONE_KNIFE));body.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);});
            context.waitFor(c->c.gui.screen() instanceof CarcassScreen);context.takeScreenshot("carcass-species-parts");
            context.runOnClient(c->{var screen=(CarcassScreen)c.gui.screen();var slot=screen.getMenu().getSlot(2);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().containerMenu.getCarried().is(Items.BONE));
            context.runOnClient(c->{var screen=(CarcassScreen)c.gui.screen();var slot=screen.getMenu().getSlot(4);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().containerMenu.getCarried().isEmpty());
            world.getServer().runOnServer(server->dev.primitivesurvival.storage.MaterialPouch.get(world.getConnection().getServerPlayer()).setItem(0,ItemStack.EMPTY));
            context.waitFor(c->!(c.gui.screen() instanceof CarcassScreen));context.takeScreenshot("carcass-closes-after-knife-removed");
            context.runOnClient(c->{var models=c.getModelManager().getBlockStateModelSet();
                for(var state:Pines.RESIN.getStateDefinition().getPossibleStates()){
                    var model=models.get(state);var sprite=model.particleMaterial().sprite();
                    if(model==models.missingModel()||!sprite.contents().name().toString().equals("primitive_survival:block/hardened_resin")||!sprite.atlasLocation().toString().equals("minecraft:textures/atlas/blocks.png"))throw new AssertionError("Every resin facing must bake with its own valid block-atlas sprite");
                }
            });
            world.getServer().runOnServer(server->{var level=world.getConnection().getServerPlayer().level();var at=origin.get();
                for(int y=1;y<=3;y++)level.setBlock(at.offset(-2,y,-3),Pines.LOG.defaultBlockState(),3);
                for(int x=-3;x<=-1;x++)for(int z=-4;z<=-2;z++)level.setBlock(at.offset(x,4,z),Pines.LEAVES.defaultBlockState(),3);
                level.setBlock(at.offset(-2,2,-3),Pines.LOG.defaultBlockState().setValue(Pines.PineLog.RESIN_LEVEL,3),3);
            });
            context.waitTicks(10);context.getInput().lookAt(origin.get().offset(-2,2,-3));context.takeScreenshot("pine-hardened-resin-block-atlas");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var level=p.level();var pos=origin.get().offset(-2,2,-3);
                level.getBlockState(pos).useWithoutItem(level,p,new BlockHitResult(Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
                if(!level.getBlockState(pos).is(Pines.LOG)||level.getBlockState(pos).getValue(Pines.PineLog.RESIN_LEVEL)!=0||!p.getInventory().contains(s->s.is(ModItems.RESIN)))throw new AssertionError("Visible pine resin remains harvestable with bare hands");
            });
        }
    }
}
