package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.brewing.PotBrews;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.crafting.HandCrafting;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.food.Bread;
import dev.primitivesurvival.metallurgy.Facilities;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import dev.primitivesurvival.metallurgy.FacilityMenu;
import dev.primitivesurvival.metallurgy.MeteoricFinish;
import dev.primitivesurvival.metallurgy.MeteoricIron;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.painting.PaintColour;
import dev.primitivesurvival.painting.Paints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Tackle2887ClientTest implements FabricClientGameTest {
    private static final String ROD_NAME = "Fitted rod";

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void shader(ClientGameTestContext c) {
        c.runOnClient(mc -> {
            try {
                var iris = Class.forName("net.irisshaders.iris.Iris");
                if (Trough2854ClientTest.BLISS.equals(iris.getMethod("getCurrentPackName").invoke(null))) return;
                var config = iris.getMethod("getIrisConfig").invoke(null);
                config.getClass().getMethod("setShaderPackName", String.class).invoke(config, Trough2854ClientTest.BLISS);
                config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, true);
                iris.getMethod("reload").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        c.waitTicks(25);
        Trough2854ClientTest.shader(c, Trough2854ClientTest.BLISS);
    }

    private static void scene(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (var pos : BlockPos.betweenClosed(9,218,-5,28,220,7)) {
            boolean rim = pos.getY()==218 || pos.getX()==9 || pos.getX()==28 || pos.getZ()==-5 || pos.getZ()==7;
            p.level().setBlock(pos, (rim ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
        }
        p.teleportTo(9.5,221,1.5);
        p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(), "time set noon");
    }

    private static void craft(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        server.accept(p -> {
            p.getInventory().setItem(7, new ItemStack(ModItems.STONE_AXE));
            p.getInventory().setItem(8, new ItemStack(ModItems.STONE_KNIFE));
            var grid = p.inventoryMenu.getCraftSlots();
            grid.setItem(1, new ItemStack(RecipeCatalog.item("primitive_survival:refined_beeswax_piece")));
            grid.setItem(4, new ItemStack(ModItems.BRANCH));
            grid.setItem(7, Paints.stack(PaintColour.base(0xe44627)));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc -> mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.FISHING_FLOAT));
        c.takeScreenshot(mode+"-wax-branch-red-paint-float");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p -> {
            var rod = new ItemStack(Items.FISHING_ROD);
            rod.set(DataComponents.MAX_DAMAGE, 96);
            rod.setDamageValue(7);
            rod.set(DataComponents.CUSTOM_NAME, Component.literal(ROD_NAME));
            p.getInventory().setItem(4, rod);
            p.getInventory().setItem(5, new ItemStack(Minerals.LEAD_NUGGET));
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.runOnClient(mc -> InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:attach_fishing_tackle"));
        int both = FishingTackle.FLOAT | FishingTackle.SINKER;
        c.waitFor(mc -> FishingTackle.on(mc.player.inventoryMenu.getResultSlot().getItem()) == both);
        c.runOnClient(mc -> {
            var rod = mc.player.inventoryMenu.getResultSlot().getItem();
            var helmet = HelmetHorns.finish(new ItemStack(Items.IRON_HELMET), "mouflon");
            var tooltips = List.of(rod, helmet).stream().map(stack -> stack.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL)
                .stream().map(Component::getContents).filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                .map(TranslatableContents::getKey).toList()).toList();
            check(tooltips.getFirst().containsAll(List.of("item.primitive_survival.fishing_float", "primitive.fishing_sinker")), "Both installed parts appear as their own tooltip lines");
            check(tooltips.getLast().contains("primitive.helmet_horns.mouflon") && !tooltips.getLast().contains("primitive.helmet_horns.tooltip"), "The helmet tooltip uses the decoration name directly");
        });
        c.takeScreenshot(mode+"-simultaneous-tackle-crafting-preview");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p -> {
            check(p.inventoryMenu.getCraftSlots().isEmpty()
                && p.getInventory().countItem(ModItems.FISHING_FLOAT)==0
                && p.getInventory().countItem(Minerals.LEAD_NUGGET)==0, "One click consumes one rod, float and lead nugget");
            var inventory = p.getInventory();
            for (int slot = 0; slot < 36; slot++) {
                if (FishingTackle.on(inventory.getItem(slot)) != both) continue;
                var fitted = inventory.removeItem(slot, 1);
                check(fitted.getDamageValue()==7 && fitted.getMaxDamage()==96 && fitted.getHoverName().getString().equals(ROD_NAME),
                    "The simultaneous craft preserves the rod's name and wear");
                inventory.setItem(0, fitted);
                break;
            }
            p.inventoryMenu.broadcastChanges();
        });
        c.waitFor(mc -> FishingTackle.on(mc.player.getMainHandItem()) == both);
    }

    private static void caneAndPoison(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        server.accept(p -> {
            p.getInventory().setItem(6,new ItemStack(ModItems.STONE_HAMMER));
            var grid = p.inventoryMenu.getCraftSlots();
            for (int slot=0;slot<9;slot++) grid.setItem(slot,new ItemStack(slot==4 ? ModItems.FIRED_BOWL : Items.SUGAR_CANE));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc -> mc.player.inventoryMenu.getResultSlot().getItem().is(ModItems.SUGAR_CANE_JUICE_BOWL));
        c.takeScreenshot(mode+"-sugar-cane-juice-hand-recipe");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p -> {
            var inventory = p.getInventory();
            int juice = inventory.findSlotMatchingItem(new ItemStack(ModItems.SUGAR_CANE_JUICE_BOWL));
            var pressedJuice = inventory.getItem(juice);
            inventory.setItem(juice,p.getMainHandItem());
            p.setItemInHand(InteractionHand.MAIN_HAND,pressedJuice);
            p.getFoodData().setFoodLevel(10);
            p.inventoryMenu.broadcastChanges();
        });
        c.waitFor(mc -> mc.player.getMainHandItem().is(ModItems.SUGAR_CANE_JUICE_BOWL));
        c.getInput().lookAt(0,0);
        c.getInput().holdKey(o -> o.keyUse);
        try {
            c.waitFor(mc -> mc.player.isUsingItem());
            c.waitFor(mc -> mc.player.getMainHandItem().is(ModItems.FIRED_BOWL));
        } finally {
            c.getInput().releaseKey(o -> o.keyUse);
        }
        server.accept(p -> check(p.getFoodData().getFoodLevel()==11 && p.getMainHandItem().is(ModItems.FIRED_BOWL),
            "Drinking the juice returns the bowl and restores one hunger point"));
        c.takeScreenshot(mode+"-drank-sugar-cane-juice");
        server.accept(p -> {
            var at = new BlockPos(9,221,3);
            p.level().setBlockAndUpdate(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState());
            var furnace = (FacilityBlockEntity)p.level().getBlockEntity(at);
            furnace.setItem(4,new ItemStack(ModItems.SUGAR_CANE_JUICE_BOWL));
            furnace.setItem(FacilityBlockEntity.FUEL,new ItemStack(Items.CHARCOAL));
            furnace.setItem(FacilityBlockEntity.EMBER,new ItemStack(ModItems.EMBER));
            p.openMenu(furnace);
        });
        c.waitFor(mc -> mc.player.containerMenu instanceof FacilityMenu m && m.getSlot(FacilityBlockEntity.OUTPUT).getItem().is(Items.SUGAR), 360);
        c.runOnClient(mc -> check(mc.player.containerMenu.getSlot(4).getItem().is(ModItems.FIRED_BOWL),"The finished hearth shows the empty bowl and sugar together"));
        c.takeScreenshot(mode+"-brown-sugar-and-returned-bowl");
        Bread2852ClientTest.take(c,4);
        Bread2852ClientTest.take(c,FacilityBlockEntity.OUTPUT);
        Bread2852ClientTest.close(c);
        server.accept(p -> {
            var grid = p.inventoryMenu.getCraftSlots();
            grid.setItem(4,new ItemStack(Bread.DOUGH));
            grid.setItem(1,p.getInventory().removeItem(p.getInventory().findSlotMatchingItem(new ItemStack(Items.SUGAR)),1));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc -> Bread.contents(mc.player.inventoryMenu.getResultSlot().getItem()).ingredients().stream().anyMatch(part -> part.item().equals("minecraft:sugar")));
        c.takeScreenshot(mode+"-sugar-in-bread-dough");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p -> {
            var grid = p.inventoryMenu.getCraftSlots();
            for (int slot=0;slot<9;slot++) grid.setItem(slot,slot==4 ? PotBrews.create("water") : new ItemStack(Items.SUGAR));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc -> PotBrews.fermenting(PotBrews.content(mc.player.inventoryMenu.getResultSlot().getItem())));
        c.takeScreenshot(mode+"-sugar-cane-wine-fermentation-recipe");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
        server.accept(p -> {
            var grid = p.inventoryMenu.getCraftSlots();
            grid.setItem(4,new ItemStack(ModItems.POISON_BOWL));
            grid.setItem(1,new ItemStack(Archery.ARROW));
            HandCrafting.refresh(p);
            p.inventoryMenu.broadcastChanges();
        });
        Bread2852ClientTest.inventory(c);
        c.waitFor(mc -> mc.player.inventoryMenu.getResultSlot().getItem().is(Archery.POISON_ARROW)
            && mc.player.inventoryMenu.getResultSlot().getItem().getCount()==1);
        c.takeScreenshot(mode+"-single-poison-arrow");
        Bread2852ClientTest.take(c,0);
        Bread2852ClientTest.close(c);
    }

    private static void fishing(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        Revision2838ClientTest.aim(c, new Vec3(21.5,220,1.5));
        int both = FishingTackle.FLOAT | FishingTackle.SINKER;
        for (int tackle : new int[]{both, FishingTackle.FLOAT, 0}) {
            cast(c, tackle);
            if (tackle == FishingTackle.FLOAT) {
                c.takeScreenshot(mode+"-bobber-with-hook");
                Revision2838ClientTest.right(c);
                c.waitFor(mc -> mc.player.fishing == null);
                server.accept(p -> p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD)));
                continue;
            }
            boolean equipped = tackle == both;
            c.takeScreenshot(mode+(equipped ? "-bobber-without-hook" : "-line-without-float"));
            c.waitFor(mc -> biting(mc.player.fishing), 1000);
            Revision2838ClientTest.right(c);
            int wear = equipped ? 8 : 1;
            c.waitFor(mc -> mc.player.fishing == null && mc.player.getMainHandItem().getDamageValue() == wear);
            server.accept(p -> {
                var catchables = p.level().getEntitiesOfClass(ItemEntity.class, new AABB(7,217,-6,30,227,8));
                var fish = equipped ? List.of(Items.COD, Items.PUFFERFISH, Items.SALMON, Items.TROPICAL_FISH) : List.of(Items.SALMON, Items.TROPICAL_FISH);
                check(catchables.stream().anyMatch(entity -> fish.contains(entity.getItem().getItem()))
                    || fish.stream().anyMatch(item -> p.getInventory().countItem(item)>0), "A natural bite drops a fish from the matching pool");
                if (equipped) {
                    p.getInventory().setItem(1, p.getMainHandItem().copy());
                    var floatRod = new ItemStack(Items.FISHING_ROD);
                    floatRod.set(ModComponents.FISHING_TACKLE, FishingTackle.FLOAT);
                    p.setItemInHand(InteractionHand.MAIN_HAND, floatRod);
                    p.inventoryMenu.broadcastChanges();
                }
            });
        }
    }

    private static void cast(ClientGameTestContext c, int tackle) {
        c.waitFor(mc -> FishingTackle.on(mc.player.getMainHandItem()) == tackle);
        Revision2838ClientTest.right(c);
        c.waitFor(mc -> mc.player.fishing != null && ((FishingTackle.Cast)mc.player.fishing).primitive$tackle() == tackle);
        c.waitTicks(20);
        c.runOnClient(mc -> {
            var hook = mc.player.fishing;
            var renderer = (FishingHookRenderer) mc.getEntityRenderDispatcher().getRenderer(hook);
            var state = renderer.createRenderState();
            renderer.extractRenderState(hook, state, 0);
            var layers = new ArrayList<RenderType>();
            var collector = new SubmitNodeStorage() {
                @Override public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer geometry) {
                    layers.add(type);
                }
            };
            renderer.submit(state, new PoseStack(), collector, new CameraRenderState());
            var line = RenderTypes.lines();
            if (!FishingTackle.has(tackle, FishingTackle.FLOAT)) {
                check(layers.equals(List.of(line)), "With no float, the cast renders only the rod line");
            } else {
                String texture = FishingTackle.has(tackle, FishingTackle.SINKER) ? "fishing_float_only" : "fishing_float";
                var bobber = RenderTypes.entityCutoutCull(Identifier.parse("primitive_survival:textures/entity/fishing/"+texture+".png"));
                check(layers.equals(List.of(bobber, line)), "The cast uses the correct float sprite and one line that ends at the float");
            }
        });
    }

    private static boolean biting(FishingHook hook) {
        if (hook == null) return false;
        try {
            var field = FishingHook.class.getDeclaredField("biting");
            field.setAccessible(true);
            return field.getBoolean(hook);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void foil(ClientGameTestContext c, Consumer<Consumer<ServerPlayer>> server, String mode) {
        Revision2838ClientTest.aim(c, new Vec3(21,221.5,1.5));
        var opal = new ItemStack(Minerals.ROUGH_OPAL);
        var meteoric = MeteoricFinish.finish(new ItemStack(MeteoricIron.ITEMS.get("meteoric_iron_knife")));
        int number = 0;
        for (var source : List.of(opal, meteoric)) {
            String item = ++number == 1 ? "opal" : "etched-knife";
            for (boolean glint : new boolean[]{false, true}) {
                var stack = source.copy();
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint);
                server.accept(p -> p.setItemInHand(InteractionHand.MAIN_HAND, stack));
                c.waitFor(mc -> mc.player.getMainHandItem().is(stack.getItem()) && mc.player.getMainHandItem().hasFoil()==glint);
                c.waitTicks(12);
                c.takeScreenshot(mode+"-"+item+(glint ? "-foil" : "-control"));
            }
        }
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        boolean iris = FabricLoader.getInstance().isModLoaded("iris");
        String mode = iris ? "bliss" : "native";
        TestWorldSave save;
        try (var world = c.worldBuilder().adjustSettings(ui -> { ui.setName("Tackle and item glint"); ui.setAllowCommands(true); }).create()) {
            Consumer<Consumer<ServerPlayer>> server = action -> world.getServer().runOnServer(s -> action.accept(world.getConnection().getServerPlayer()));
            world.getConnection().waitForChunksRender();
            server.accept(Tackle2887ClientTest::scene);
            if (iris) shader(c);
            craft(c, server, mode);
            fishing(c, server, mode);
            caneAndPoison(c, server, mode);
            foil(c, server, mode);
            save = world.getWorldSave();
        }
        try (var world = save.open()) {
            world.getConnection().waitForChunksRender();
            c.waitFor(mc -> FishingTackle.on(mc.player.getInventory().getItem(1)) == 3);
            c.runOnClient(mc -> {
                var rod = mc.player.getInventory().getItem(1);
                check(rod.getDamageValue()==8 && rod.getMaxDamage()==96 && rod.getHoverName().getString().equals(ROD_NAME),
                    "Both fittings and wear survive saving and reopening the world");
                check(mc.player.getInventory().countItem(Archery.POISON_ARROW)==1,"The poison arrow survives the same disk reopen");
            });
        }
        PrimitiveSurvival.LOGGER.info("REVISION2888_CLIENT_OK mode={} realFloatCraft=true realBites=true actualReopen=true sugarAndWine=true poisonArrows=true", mode);
    }
}
