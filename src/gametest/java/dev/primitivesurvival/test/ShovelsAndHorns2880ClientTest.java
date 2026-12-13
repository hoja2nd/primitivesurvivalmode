package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassMenu;
import dev.primitivesurvival.client.FacilityScreen;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.world.PebbleBlock;
import dev.primitivesurvival.world.SurfaceResources;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class ShovelsAndHorns2880ClientTest implements FabricClientGameTest {
    private static final String P = "primitive_survival:";
    private static final BlockPos HEARTH = new BlockPos(2,221,0);

    private static void check(boolean condition,String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    private static void creativeOffhand(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        server.accept(p->{
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD,HelmetHorns.finish(new ItemStack(Items.IRON_HELMET),"deer"));
        });
        c.waitFor(mc->mc.player.getAbilities().instabuild && HelmetHorns.kind(mc.player.getItemBySlot(EquipmentSlot.HEAD)).equals("deer"));
        c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        c.setScreen(()->new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        c.waitFor(mc->mc.gui.screen() instanceof CreativeModeInventoryScreen);
        int visibleSlot = c.computeOnClient(mc->{
            var screen = (CreativeModeInventoryScreen)mc.gui.screen();
            try {
                var method = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab",CreativeModeTab.class);
                method.setAccessible(true);
                method.invoke(screen,BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.parse(P+"items")));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            var menu = screen.getMenu();
            // Populate the catalog from its production item source in the isolated client.
            menu.items.clear();
            menu.items.addAll(dev.primitivesurvival.CreativeCatalog.entries());
            int found = IntStream.range(0,menu.items.size()).filter(i->menu.items.get(i).is(Torches.ITEM)).findFirst().orElseThrow();
            int maximumRow = Math.max(0,(menu.items.size()+8)/9-5);
            int row = Math.min(found/9,maximumRow);
            menu.scrollTo(maximumRow==0?0:row/(float)maximumRow);
            int index = found-9*row;
            check(menu.getSlot(index).getItem().is(Torches.ITEM),"Real creative catalog viewport contains the lit torch");
            return index;
        });
        Revision2859ClientTest.click(c,visibleSlot);
        Revision2859ClientTest.tab(c,CreativeModeTab.Type.INVENTORY);
        for (int i=0;i<3;i++) {
            Revision2859ClientTest.click(c,45);
            c.waitFor(mc->Torches.is(mc.player.getOffhandItem()));
            Revision2859ClientTest.one(c);
            c.waitTicks(24);
            if (i==0) c.takeScreenshot("2882-"+mode+"-decorated-helmet-and-creative-offhand-torch");
            Revision2859ClientTest.click(c,45);
            c.waitFor(mc->mc.player.getOffhandItem().isEmpty());
            Revision2859ClientTest.one(c);
        }
        Revision2859ClientTest.click(c,9);
        Bread2852ClientTest.close(c);
        server.accept(p->{
            check(p.getInventory().countItem(Torches.ITEM)==1,"The creative clicks leave one torch on the server");
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
            p.setGameMode(GameType.SURVIVAL);
            p.inventoryMenu.broadcastChanges();
        });
        c.waitFor(mc->!mc.player.getAbilities().instabuild);
        c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void decorate(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        Bread2852ClientTest.inventory(c);
        String name = c.computeOnClient(mc->Component.translatable("primitive.recipe.helmet_horns").getString());
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
            .map(EditBox.class::cast).findFirst().orElseThrow().setValue(name));
        c.clickScreenButton(name);
        c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasGhostPreview());
        for (int i=0;i<3;i++) {
            c.takeScreenshot("2882-"+mode+"-one-decoration-ghost-"+i);
            c.waitTicks(20);
        }
        Bread2852ClientTest.close(c);
        server.accept(p->{
            var goat=EntityTypes.GOAT.create(p.level(),EntitySpawnReason.COMMAND);
            p.setItemInHand(InteractionHand.MAIN_HAND,goat.createHorn());
        });
        c.waitFor(mc->mc.player.getMainHandItem().is(ModItems.MOUFLON_HORN));
        c.getInput().lookAt(180,-20);
        Revision2838ClientTest.right(c);
        c.runOnClient(mc->check(!mc.player.isUsingItem(),"Right click does not start playing a migrated horn"));
        server.accept(p->{
            check(p.getMainHandItem().is(ModItems.MOUFLON_HORN) && !p.isUsingItem(),"Server keeps the silent horn as a normal material");
            p.getInventory().clearContent();
            p.getInventory().setItem(0,new ItemStack(ModItems.STONE_KNIFE));
            p.getInventory().setItem(1,new ItemStack(Items.IRON_HELMET));
            p.getInventory().setItem(2,new ItemStack(ModItems.RESIN));
            var animal=dev.primitivesurvival.entities.Wildlife.TYPES.get("mouflon").create(p.level(),EntitySpawnReason.COMMAND);
            animal.setPos(.5,221,2.5);
            animal.setNoAi(true);
            animal.setSilent(true);
            p.level().addFreshEntity(animal);
            animal.hurtServer(p.level(),p.damageSources().playerAttack(p),1000);
            var carcass=p.level().getEntitiesOfClass(CarcassEntity.class,animal.getBoundingBox().inflate(3),body->animal.getUUID().equals(body.source())).getFirst();
            carcass.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        });
        c.waitFor(mc->mc.player.containerMenu instanceof CarcassMenu menu && menu.getSlot(3).getItem().is(ModItems.MOUFLON_HORN)
            && menu.getSlot(3).getItem().getCount()==2);
        c.takeScreenshot("2883-"+mode+"-mouflon-carcass-colored-horn-icon");
        Bread2852ClientTest.take(c,3);
        Bread2852ClientTest.close(c);
        Bread2852ClientTest.inventory(c);
        c.runOnClient(mc->mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
            .map(EditBox.class::cast).findFirst().orElseThrow().setValue(name));
        c.clickScreenButton(name);
        c.waitFor(mc->HelmetHorns.kind(mc.player.inventoryMenu.getResultSlot().getItem()).equals("mouflon"));
        c.takeScreenshot("2882-"+mode+"-mouflon-horn-decoration-crafts-from-recovered-horns");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p->{
            int index=IntStream.range(0,36).filter(i->HelmetHorns.kind(p.getInventory().getItem(i)).equals("mouflon")).findFirst().orElseThrow();
            p.setItemSlot(EquipmentSlot.HEAD,p.getInventory().removeItem(index,1));
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_SHOVEL));
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Torches.ITEM));
        });
        c.waitFor(mc->HelmetHorns.kind(mc.player.getItemBySlot(EquipmentSlot.HEAD)).equals("mouflon") && Torches.is(mc.player.getOffhandItem()));
        c.runOnClient(mc->mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        c.getInput().lookAt(24,-12);
        c.waitTicks(18);
        c.takeScreenshot("2882-"+mode+"-mouflon-helmet-torch-and-iron-shovel");
        c.runOnClient(mc->{mc.options.setCameraType(CameraType.FIRST_PERSON);mc.options.fov().set(45);});
        var front = new Vec3(.5,221,2.2);
        server.accept(p->{
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            var stand=EntityTypes.ARMOR_STAND.create(p.level(),EntitySpawnReason.COMMAND);
            stand.setPos(front);
            stand.setYRot(180);
            stand.setItemSlot(EquipmentSlot.HEAD,p.getItemBySlot(EquipmentSlot.HEAD).copy());
            p.level().addFreshEntity(stand);
        });
        c.waitFor(mc->mc.player.getOffhandItem().isEmpty());
        c.waitTicks(26);
        Revision2838ClientTest.aim(c,front.add(0,1.63,0));
        c.takeScreenshot("2885-"+mode+"-forward-horns-front");
        server.accept(p->p.teleportTo(2.5,221,1.8));
        c.waitTicks(6);
        Revision2838ClientTest.aim(c,front.add(0,1.63,0));
        c.takeScreenshot("2885-"+mode+"-forward-horns-profile");
        server.accept(p->p.teleportTo(2.15,221,.65));
        c.waitTicks(6);
        Revision2838ClientTest.aim(c,front.add(0,1.63,0));
        c.takeScreenshot("2885-"+mode+"-forward-horns-three-quarter");
        server.accept(p->p.teleportTo(1.9,221,3.8));
        c.waitTicks(6);
        Revision2838ClientTest.aim(c,front.add(0,1.63,0));
        c.takeScreenshot("2885-"+mode+"-forward-horns-opposite-angle");
        server.accept(p->p.teleportTo(.5,221,.5));
    }

    private static void animalHorns(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        var ramPosition = new Vec3(3.2,221,-2.6);
        var lambPosition = new Vec3(3.2,221,-4.5);
        server.accept(p->{
            for (boolean baby : new boolean[]{false, true}) {
                var animal=dev.primitivesurvival.entities.Wildlife.TYPES.get("mouflon").create(p.level(),EntitySpawnReason.COMMAND);
                animal.setBaby(baby);
                animal.setPos(baby?lambPosition:ramPosition);
                animal.setNoAi(true);
                animal.setSilent(true);
                animal.setYRot(180);
                animal.setYHeadRot(180);
                animal.yBodyRot=180;
                p.level().addFreshEntity(animal);
            }
            p.teleportTo(5.4,221,-2.8);
        });
        c.waitTicks(16);
        c.runOnClient(mc->{
            var model = new dev.primitivesurvival.client.WildAnimalRenderer.Model(
                dev.primitivesurvival.client.WildAnimalRenderer.Model.layer("mouflon").bakeRoot(),"mouflon");
            var horns = model.root().getChild("head").getChild("horns");
            for(int side:new int[]{-1,1}) {
                var horn = horns.getChild("horn_"+side);
                var cube = (dev.primitivesurvival.client.SkinMeshCube)
                    ((dev.primitivesurvival.client.mixin.ArmPartAccessor)(Object)horn).primitive$cubes().getFirst();
                check(cube.faces().length==50 && cube.maxZ>5.5F && cube.minY<-2F && cube.maxY>2.8F
                    && Math.abs(horn.x-side*2.43F)<.001F,"Each mounted mesh rises, bends back, then curls down on its own side");
            }
            var state = new dev.primitivesurvival.client.WildAnimalRenderer.State();
            model.setupAnim(state);
            check(horns.visible,"An adult shows its curved horns");
            state.isBaby=true;
            model.setupAnim(state);
            check(!horns.visible,"The lamb retains its bare head");
        });
        Revision2838ClientTest.aim(c,ramPosition.add(0,1.2,0));
        c.takeScreenshot("2882-"+mode+"-adult-mouflon-horn-profile");
        server.accept(p->p.teleportTo(4.8,221,-4.9));
        c.waitTicks(6);
        Revision2838ClientTest.aim(c,ramPosition.add(0,1.22,-.4));
        c.takeScreenshot("2882-"+mode+"-adult-mouflon-and-lamb");
        server.accept(p->p.teleportTo(.5,221,.5));
    }

    private static void shovels(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        server.accept(p->{
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.runOnClient(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select(P+"stone_shovel"));
        c.waitFor(mc->InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasGhostPreview());
        c.takeScreenshot("2884-"+mode+"-shovel-recipe-alternative-1");
        c.waitTicks(20);
        c.takeScreenshot("2884-"+mode+"-shovel-recipe-alternative-2");
        Bread2852ClientTest.close(c);
        server.accept(p->{
            p.getInventory().clearContent();
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            var items=List.of(Items.STONE_SHOVEL,RecipeCatalog.item(P+"bronze_shovel"),Items.IRON_SHOVEL,
                RecipeCatalog.item(P+"bronze_shovel_head"),ModItems.IRON_SHOVEL_HEAD);
            for (int i=0;i<items.size();i++) p.getInventory().setItem(9+i,new ItemStack(items.get(i)));
            p.inventoryMenu.getCraftSlots().setItem(1,new ItemStack(ModItems.HORNFELS_PEBBLE));
            p.inventoryMenu.getCraftSlots().setItem(4,new ItemStack(Items.BAMBOO));
            p.inventoryMenu.getCraftSlots().setItem(7,new ItemStack(ModItems.ROPE));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Items.STONE_SHOVEL));
        c.takeScreenshot("2884-"+mode+"-stone-shovel-crafted-with-bamboo");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p->{
            check(p.getInventory().countItem(Items.STONE_SHOVEL)==2 && p.inventoryMenu.getCraftSlots().isEmpty(),
                "One actual output click consumes the bamboo shaft and yields a second shovel");
            p.level().setBlock(HEARTH,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
            p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
            var hearth=(FacilityBlockEntity)p.level().getBlockEntity(HEARTH);
            hearth.setItem(5,new ItemStack(Minerals.BRONZE_INGOT));
            hearth.setItem(8,new ItemStack(Minerals.BRONZE_INGOT));
            hearth.setItem(FacilityBlockEntity.EMBER,new ItemStack(ModItems.EMBER));
            hearth.setItem(FacilityBlockEntity.FUEL,new ItemStack(Items.CHARCOAL));
            p.openMenu(hearth);
        });
        c.waitFor(mc->mc.gui.screen() instanceof FacilityScreen);
        c.takeScreenshot("2882-"+mode+"-bronze-ingots-vertical-at-right");
        c.waitFor(mc->mc.player.containerMenu.getSlot(FacilityBlockEntity.OUTPUT).getItem()
            .is(RecipeCatalog.item(P+"bronze_shovel_head")),300);
        c.takeScreenshot("2882-"+mode+"-bronze-head-forged-in-the-large-hearth");
        Bread2852ClientTest.close(c);
    }

    private static void branchModels(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        var medium = new BlockPos(3,221,5);
        var large = new BlockPos(5,221,5);
        server.accept(p->{
            p.teleportTo(4.5,221,2.5);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            for (int x=2; x<=7; x++) for (int z=4; z<=7; z++)
                p.level().setBlock(new BlockPos(x,220,z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        });
        for (int rotation : List.of(0, 1)) {
            server.accept(p->{
                p.level().setBlock(medium,SurfaceResources.MEDIUM_BRANCH.defaultBlockState().setValue(PebbleBlock.ROTATION, rotation),3);
                p.level().setBlock(large,SurfaceResources.LARGE_BRANCH.defaultBlockState().setValue(PebbleBlock.ROTATION, rotation),3);
            });
            c.waitFor(mc->mc.level.getBlockState(large).is(SurfaceResources.LARGE_BRANCH)
                && mc.level.getBlockState(large).getValue(PebbleBlock.ROTATION)==rotation);
            c.waitTicks(12);
            Revision2838ClientTest.aim(c,new Vec3(4.65,221,5.5));
            c.takeScreenshot("2884-"+mode+"-medium-and-large-branches-rotation-"+rotation);
        }
    }

    private static void fishing(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        server.accept(p->{
            p.getInventory().clearContent();
            p.getInventory().setItem(9,new ItemStack(ModItems.BONE_FISHING_HOOK));
            p.getInventory().setItem(10,new ItemStack(ModItems.BRONZE_FISHING_HOOK));
            p.getInventory().setItem(11,new ItemStack(ModItems.IRON_FISHING_HOOK));
            var grid=p.inventoryMenu.getCraftSlots();
            grid.setItem(6,new ItemStack(ModItems.THICK_BRANCH));
            grid.setItem(4,new ItemStack(ModItems.ROPE));
            grid.setItem(8,new ItemStack(ModItems.IRON_FISHING_HOOK));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc->mc.player.inventoryMenu.getResultSlot().getItem().is(Items.FISHING_ROD)
            && mc.player.inventoryMenu.getResultSlot().getItem().getMaxDamage()==96);
        c.takeScreenshot("2885-"+mode+"-hook-art-and-rod-layout");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p->{
            var index=IntStream.range(0,36).filter(i->p.getInventory().getItem(i).is(Items.FISHING_ROD)).findFirst().orElseThrow();
            var rod=p.getInventory().removeItem(index,1);
            check(rod.getMaxDamage()==96 && p.inventoryMenu.getCraftSlots().isEmpty(), "An actual output click assembles the iron-hook rod");
            p.setItemInHand(InteractionHand.MAIN_HAND,rod);
            for (var pos:BlockPos.betweenClosed(9,218,-5,28,220,7)) {
                boolean rim=pos.getY()==218 || pos.getX()==9 || pos.getX()==28 || pos.getZ()==-5 || pos.getZ()==7;
                p.level().setBlock(pos,(rim?Blocks.STONE:Blocks.WATER).defaultBlockState(),2);
            }
            p.teleportTo(9.5,221,1.5);
            p.inventoryMenu.broadcastChanges();
        });
        c.waitFor(mc->mc.player.getMainHandItem().is(Items.FISHING_ROD) && mc.player.getX()>9);
        Revision2838ClientTest.aim(c,new Vec3(21.5,220,1.5));
        c.takeScreenshot("2885-"+mode+"-wooden-rod-in-hand");
        Revision2838ClientTest.right(c);
        c.waitFor(mc->mc.player.fishing!=null);
        c.waitTicks(20);
        c.takeScreenshot("2885-"+mode+"-native-line-without-float");
        java.lang.reflect.Field biting;
        try {
            biting=FishingHook.class.getDeclaredField("biting");
            biting.setAccessible(true);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Cannot inspect the native bite state",error);
        }
        c.waitFor(mc->{
            try {
                return mc.player.fishing!=null && biting.getBoolean(mc.player.fishing);
            } catch (IllegalAccessException error) {
                throw new AssertionError("Cannot inspect the native bite state",error);
            }
        },1000);
        Revision2838ClientTest.right(c);
        c.waitFor(mc->mc.player.fishing==null && mc.player.getMainHandItem().getDamageValue()==1);
        server.accept(p->check(p.getMainHandItem().getMaxDamage()==96 && p.getMainHandItem().getDamageValue()==1 && p.fishing==null,
            "The native bite and reel consume one durability even with the float hidden"));
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        boolean iris=FabricLoader.getInstance().isModLoaded("iris");
        String mode=iris?"bliss":"native";
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Shovels and horn decoration");ui.setAllowCommands(true);}).create()) {
            Consumer<Consumer<ServerPlayer>> server=f->world.getServer().runOnServer(s->f.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{
                p.teleportTo(.5,221,.5);
                for (int x=-8;x<=8;x++) for (int z=-8;z<=8;z++) p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);
                p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
            });
            world.getConnection().waitForChunksRender();
            if (iris) Palette2858ClientTest.shader(c,Trough2854ClientTest.BLISS);
            creativeOffhand(c,server,mode);
            decorate(c,server,mode);
            animalHorns(c,server,mode);
            shovels(c,server,mode);
            branchModels(c,server,mode);
            fishing(c,server,mode);
        }
        PrimitiveSurvival.LOGGER.info("FISHING_HORNS2885_CLIENT_OK mode={} hookAndRodArt=true nativeBiteAndReel=true hornsForwardFromRoot=true",mode);
    }
}
