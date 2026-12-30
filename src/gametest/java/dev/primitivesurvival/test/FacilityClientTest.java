package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.metallurgy.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
public final class FacilityClientTest implements FabricClientGameTest {
    private void click(ClientGameTestContext context,int index) {
        context.runOnClient(c->{var screen=(FacilityScreen)c.gui.screen();var slot=screen.getMenu().getSlot(index);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
            var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,0));screen.mouseClicked(event,false);screen.mouseReleased(event);});
    }
    @Override public void runTest(ClientGameTestContext context) {
        var reload=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        context.runOnClient(c -> {c.options.languageCode="en_us";c.getLanguageManager().setSelected("en_us");reload.set(c.reloadResourcePacks());});
        context.waitFor(c -> reload.get().isDone() && c.gui.overlay()==null);
        try(var world=context.worldBuilder().adjustSettings(ui -> {ui.setName("Primitive Forge Integration");ui.setAllowCommands(true);}).create()) {
            world.getConnection().waitForChunksRender();var pos=new java.util.concurrent.atomic.AtomicReference<BlockPos>();
            world.getServer().runOnServer(server -> {
                var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
                // Keep one bloom for the live preview after the two selected batches finish.
                p.getInventory().setItem(0,new ItemStack(ModItems.IRON_BLOOM,3));p.getInventory().setItem(1,new ItemStack(ModItems.GRANITE_PEBBLE));
                var at=p.blockPosition().offset(2,0,0);pos.set(at);p.level().setBlock(at,Facilities.BLOCKS[4].defaultBlockState(),3);
                var be=(FacilityBlockEntity)p.level().getBlockEntity(at);be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.CHARCOAL,2));
                p.level().getBlockState(at).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));
            });
            context.waitFor(c -> c.gui.screen() instanceof FacilityScreen s && s.getMenu().station()==4 && InventoryRecipeBook.get(s).hasCatalog());
            context.runOnClient(c->c.gui.screen().children().stream().filter(w->w instanceof net.minecraft.client.gui.components.EditBox).map(w->(net.minecraft.client.gui.components.EditBox)w).findFirst().orElseThrow().setValue("Iron Ingot"));
            context.clickScreenButton("Iron Ingot");context.clickScreenButton("Iron Ingot");
            world.getServer().waitFor(server -> ((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(pos.get())).burn>0);
            context.waitTicks(10);context.takeScreenshot("forge-book-and-working-tool");
            context.waitTicks(600);
            world.getServer().waitFor(server -> ((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(pos.get())).getItem(9).is(Items.IRON_INGOT));
            context.runOnClient(c -> {
                var screen=(FacilityScreen)c.gui.screen();var slot=screen.getMenu().getSlot(9);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,1));
                screen.mouseClicked(event,false);screen.mouseReleased(event);
            });
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().contains(s -> s.is(Items.IRON_INGOT)&&s.getCount()==2));
            world.getServer().runOnServer(server -> {
                var be=(FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(pos.get());
                var p=world.getConnection().getServerPlayer();
                if(p.getInventory().countItem(ModItems.IRON_BLOOM)!=1 || ToolWear.damage(p.getInventory().getItem(1))!=4
                    || !be.getItem(0).isEmpty()||!be.getItem(21).isEmpty())throw new AssertionError("Actual facility book must consume bloom and wear the hammer in the inventory");
            });
            context.takeScreenshot("forge-completed-iron");
            context.runOnClient(c->{var screen=(FacilityScreen)c.gui.screen();if(screen.getMenu().getSlot(21).isActive()||InventoryRecipeBook.get(screen).hasGhostPreview())throw new AssertionError("No hammer slot or stale ghost ingredients after a successful craft");
                screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.EditBox).map(w->(net.minecraft.client.gui.components.EditBox)w).findFirst().orElseThrow().setValue("Iron Hammer Head");});
            var anvilSounds=new java.util.concurrent.atomic.AtomicInteger();
            net.minecraft.client.sounds.SoundEventListener anvilListener=(sound,event,range)->{if(sound.getIdentifier().toString().equals("minecraft:block.anvil.use"))anvilSounds.incrementAndGet();};
            context.runOnClient(c->c.getSoundManager().addListener(anvilListener));
            context.clickScreenButton("Iron Hammer Head");context.waitTicks(210);
            world.getServer().waitFor(server->((FacilityBlockEntity)world.getConnection().getServerPlayer().level().getBlockEntity(pos.get())).getItem(9).is(ModItems.IRON_HAMMER_HEAD));
            context.takeScreenshot("iron-hammer-head-two-horizontal-ingots-completed");
            context.runOnClient(c->{c.getSoundManager().removeListener(anvilListener);if(anvilSounds.get()!=1||c.options.getFinalSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER)!=0)throw new AssertionError("Head forging delivers exactly one native anvil sound while test game audio stays muted");});
            context.runOnClient(c->{var screen=(FacilityScreen)c.gui.screen();var slot=screen.getMenu().getSlot(9);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().getInventory().contains(s->s.is(ModItems.IRON_HAMMER_HEAD)));
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.getInventory().setItem(3,new ItemStack(ModItems.BRANCH));p.inventoryMenu.broadcastChanges();});
            context.runOnClient(c->{c.player.closeContainer();c.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(c.player));});
            context.waitFor(c->InventoryRecipeBook.get((net.minecraft.client.gui.screens.inventory.InventoryScreen)c.gui.screen()).hasCatalog());
            context.runOnClient(c->c.gui.screen().children().stream().filter(w->w instanceof net.minecraft.client.gui.components.EditBox).map(w->(net.minecraft.client.gui.components.EditBox)w).findFirst().orElseThrow().setValue("Iron Hammer"));
            context.clickScreenButton("Iron Hammer");context.waitTicks(6);
            context.runOnClient(c->{var screen=(net.minecraft.client.gui.screens.inventory.InventoryScreen)c.gui.screen();var slot=c.player.inventoryMenu.getSlot(0);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().getInventory().contains(s->s.is(ModItems.IRON_HAMMER)));
            context.takeScreenshot("iron-head-and-one-medium-branch-hand-assembly");
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();p.level().getBlockState(pos.get()).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(pos.get()),Direction.UP,pos.get(),false));});
            context.waitFor(c->c.gui.screen() instanceof FacilityScreen);
            // Reproduce source -> cursor -> inventory -> cursor -> another slot through real click packets.
            click(context,10);context.waitFor(c->Embers.is(c.player.containerMenu.getCarried()));
            click(context,23);context.waitFor(c->Embers.is(c.player.containerMenu.getSlot(23).getItem())&&c.player.containerMenu.getCarried().isEmpty());
            context.waitTicks(30);click(context,23);context.waitFor(c->Embers.is(c.player.containerMenu.getCarried()));
            click(context,24);context.waitTicks(10);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var be=(FacilityBlockEntity)p.level().getBlockEntity(pos.get());
                if(!Embers.is(p.getInventory().getItem(11))||!Embers.is(be.getItem(10))||!p.getInventory().getItem(11).has(ModComponents.EMBER_DEADLINE))throw new AssertionError("Copied ember must remain a real expiring server item after moving twice");});
            context.takeScreenshot("ember-copy-moved-twice-and-preserved");context.setScreen(()->null);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var at=pos.get().offset(2,0,0);p.level().setBlock(at,Facilities.BLOCKS[3].defaultBlockState(),3);
                var be=(FacilityBlockEntity)p.level().getBlockEntity(at);be.setItem(4,new ItemStack(Items.CLAY_BALL));be.setItem(10,new ItemStack(ModItems.EMBER));be.setItem(11,new ItemStack(Items.OAK_PLANKS));
                p.level().getBlockState(at).useWithoutItem(p.level(),p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));});
            context.waitFor(c->c.gui.screen() instanceof FacilityScreen screen&&screen.getMenu().station()==3&&InventoryRecipeBook.get(screen).hasCatalog());
            context.runOnClient(c->{var menu=((FacilityScreen)c.gui.screen()).getMenu();long input=menu.slots.subList(0,9).stream().filter(s->s.isActive()).count(),fuel=menu.slots.subList(10,20).stream().filter(s->s.isActive()).count();if(input!=1||fuel!=5||menu.getSlot(20).isActive())throw new AssertionError("Small hearth client must expose one input and five fuels only");});
            context.takeScreenshot("small-hearth-book-five-fuel-slots");
            context.waitTicks(210);
            context.runOnClient(c->{var screen=(FacilityScreen)c.gui.screen();var slot=screen.getMenu().getSlot(9);var bounds=(dev.primitivesurvival.client.mixin.ContainerScreenAccessor)(Object)screen;
                var event=new net.minecraft.client.input.MouseButtonEvent(bounds.primitive$getLeft()+slot.x+8,bounds.primitive$getTop()+slot.y+8,new net.minecraft.client.input.MouseButtonInfo(1,1));screen.mouseClicked(event,false);screen.mouseReleased(event);});
            world.getServer().waitFor(server->world.getConnection().getServerPlayer().getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,net.minecraft.resources.Identifier.parse("minecraft:brick"))));
        }
    }
}
