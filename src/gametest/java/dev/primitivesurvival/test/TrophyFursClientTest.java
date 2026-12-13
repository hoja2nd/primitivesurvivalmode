package dev.primitivesurvival.test;

import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.client.FoxCoatRenderState;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.TrophyFurModels;
import dev.primitivesurvival.client.WildAnimalRenderer;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import dev.primitivesurvival.entities.FurVariants;
import dev.primitivesurvival.entities.WildAnimal;
import dev.primitivesurvival.entities.Wildlife;
import dev.primitivesurvival.equipment.TrophyFurs;
import dev.primitivesurvival.equipment.TrophyFurs.Fur;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class TrophyFursClientTest implements FabricClientGameTest {
    private static void check(boolean pass, String why) {
        if (!pass) throw new AssertionError(why);
    }

    private static void aim(ClientGameTestContext client, Vec3 point) {
        float[] angles = client.computeOnClient(mc -> {
            var delta = point.subtract(mc.player.getEyePosition());
            return new float[]{(float)Math.toDegrees(Math.atan2(-delta.x, delta.z)),
                (float)-Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance()))};
        });
        client.getInput().lookAt(angles[0], angles[1]);
        client.waitTicks(5);
    }

    private static void verifyHeadwearGeometry() {
        try {
            var geometry = TrophyFurModels.class.getDeclaredMethod("geometry", String.class, PartPose.class, float.class);
            geometry.setAccessible(true);
            for (String fox : List.of("red_fox", "silver_fox", "snow_fox")) {
                var head = ((LayerDefinition)geometry.invoke(null, fox, PartPose.ZERO, 0F)).bakeRoot().getChild("head");
                var tail = head.getChild("tail");
                check(tail.x == 0F && tail.z > 5F && tail.yRot == 0F && tail.zRot == 0F,
                    "Every fox hat anchors its tail behind the head's center");
                var brush = tail.getChild("brush");
                check(brush.x == 0F && brush.getChild("tip").x == 0F,
                    "The brush and tip also stay on the centerline");
                var helmetHead = ((LayerDefinition)geometry.invoke(null, fox, PartPose.ZERO, -1F)).bakeRoot().getChild("head");
                check(helmetHead.getChild("tail").y == tail.y - 1F,
                    "The fox's tail follows the crown when its hat is mounted over a helmet");
            }
            var panda = ((LayerDefinition)geometry.invoke(null, "panda", PartPose.ZERO, 0F))
                .bakeRoot().getChild("head").getChild("pelt");
            check(halfWidth(panda) - halfWidth(panda.getChild("face")) > .04F,
                "Both panda cheeks sit inside the cap sides while keeping their UVs");
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static float halfWidth(ModelPart part) {
        float halfWidth = 0;
        for (var box : ((ArmPartAccessor)(Object)part).primitive$cubes()) {
            for (var face : box.polygons) {
                for (var vertex : face.vertices()) halfWidth = Math.max(halfWidth, Math.abs(vertex.x()));
            }
        }
        return halfWidth;
    }

    private static final class IconPreview extends Screen {
        private static final List<Fur> FURS = List.of(Fur.RED_FOX, Fur.SILVER_FOX, Fur.SNOW_FOX, Fur.GRIZZLY,
            Fur.POLAR_BEAR, Fur.PANDA, Fur.TIGER, Fur.WHITE_TIGER);
        private static final List<String> NAMES = List.of("붉은여우", "은여우", "북극여우", "그리즐리",
            "북극곰", "판다", "호랑이", "백호");

        IconPreview() { super(Component.literal("모자와 가죽")); }
        @Override public boolean isPauseScreen() { return false; }

        @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
            g.fill(0, 0, width, height, 0xff182624);
            int inset = 12;
            int tile = (width - 2 * inset) / 4;
            int row = (height - 54) / 2;
            float scale = Math.min(2.5F, (tile - 12) / 32F);
            g.text(font, "모자와 가죽", inset, 12, 0xfffbf2de, false);
            g.text(font, "왼쪽은 모자, 오른쪽은 머리와 몸통 가죽", inset, 27, 0xffc7d7cc, false);
            for (int i = 0; i < FURS.size(); i++) {
                var fur = FURS.get(i);
                int x = inset + i % 4 * tile;
                int y = 46 + i / 4 * row;
                g.fill(x + 2, y, x + tile - 2, y + row - 5, 0xffd8cbb0);
                g.text(font, NAMES.get(i), x + 8, y + 7, 0xff22342a, false);
                g.pose().pushMatrix();
                g.pose().translate(x + (tile - 32 * scale) / 2, y + 20);
                g.pose().scale(scale, scale);
                g.item(new ItemStack(fur.hat()), 0, 0);
                g.item(new ItemStack(fur.material()), 16, 0);
                g.pose().popMatrix();
            }
        }
    }

    private static void captureIcons(ClientGameTestContext client) {
        int[] previous = client.computeOnClient(mc -> new int[]{mc.getWindow().getScreenWidth(),
            mc.getWindow().getScreenHeight(), mc.options.guiScale().get()});
        try {
            client.getInput().resizeWindow(1600, 1000);
            client.runOnClient(mc -> {
                mc.options.guiScale().set(4);
                mc.resizeGui();
            });
            // The native GUI item atlas then renders each icon into a 64-pixel slot.
            client.waitFor(mc -> mc.getWindow().getGuiScale() >= 4);
            client.setScreen(IconPreview::new);
            client.waitTicks(10);
            client.takeScreenshot("2906-headwear-and-pelts");
        } finally {
            client.runOnClient(mc -> {
                mc.gui.setScreen(null);
                mc.options.guiScale().set(previous[2]);
                mc.resizeGui();
            });
            client.getInput().resizeWindow(previous[0], previous[1]);
        }
    }

    private static void requestTigerWarning(WildAnimal tiger) {
        try {
            var warning = WildAnimal.class.getDeclaredMethod("playTigerWarning");
            warning.setAccessible(true);
            warning.invoke(tiger);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    @Override public void runTest(ClientGameTestContext client) {
        var hats = new ArrayList<UUID>();
        var wildlife = new ArrayList<UUID>();
        var language = new AtomicReference<CompletableFuture<Void>>();
        client.runOnClient(mc -> {
            mc.options.languageCode = "ko_kr";
            mc.getLanguageManager().setSelected("ko_kr");
            language.set(mc.reloadResourcePacks());
        });
        client.waitFor(mc -> language.get().isDone() && mc.gui.overlay() == null);
        try (var world = client.worldBuilder().adjustSettings(ui -> {
            ui.setWorldType(ui.getNormalPresetList().getFirst());
            ui.setSeed("290417");
            ui.setName("Trophy Furs QA");
            ui.setAllowCommands(true);
        }).create()) {
            client.runOnClient(mc -> { mc.options.fov().set(45); mc.options.setCameraType(CameraType.FIRST_PERSON); });
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setGameMode(GameType.CREATIVE);
                player.getInventory().clearContent();
                player.teleportTo(.5, 301, .5);
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(), "time set noon");
                var level = player.level();
                for (var pos : BlockPos.betweenClosed(new BlockPos(-12,300,-7), new BlockPos(12,300,16))) {
                    level.setBlock(pos, Blocks.POLISHED_ANDESITE.defaultBlockState(), 2);
                }
                var items = new ArrayList<>(List.of(new ItemStack(Fur.RED_FOX.hat()),
                    new ItemStack(Fur.SILVER_FOX.hat()), new ItemStack(Fur.SNOW_FOX.hat())));
                for (var fur : List.of(Fur.GRIZZLY, Fur.POLAR_BEAR, Fur.PANDA, Fur.TIGER, Fur.WHITE_TIGER)) {
                    var helmet = new ItemStack(Items.IRON_HELMET);
                    helmet.set(ModComponents.HELMET_HIDE, fur.id());
                    items.add(helmet);
                }
                items.add(new ItemStack(Fur.PANDA.hat()));
                var foxHelmet = new ItemStack(Items.IRON_HELMET);
                foxHelmet.set(ModComponents.HELMET_HIDE, Fur.SILVER_FOX.id());
                items.add(foxHelmet);
                for (int i = 0; i < items.size(); i++) {
                    var stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
                    stand.setPos(-4.8 + i * 1.4, 301, 5);
                    stand.setYRot(180);
                    stand.setItemSlot(EquipmentSlot.HEAD, items.get(i));
                    level.addFreshEntity(stand);
                    hats.add(stand.getUUID());
                }
                for (int i = 0; i < 4; i++) {
                    var animal = (i < 2 ? EntityTypes.FOX : Wildlife.TYPES.get("tiger")).create(level, EntitySpawnReason.COMMAND);
                    animal.setNoAi(true);
                    animal.setPos(-3.6 + i * 2.6, 301, 12);
                    animal.setYRot(180);
                    animal.setYBodyRot(180);
                    animal.setYHeadRot(180);
                    if (i == 1) FurVariants.setCoat(animal, FurVariants.SILVER_FOX);
                    if (i == 3) FurVariants.setCoat(animal, FurVariants.WHITE_TIGER);
                    level.addFreshEntity(animal);
                    wildlife.add(animal.getUUID());
                }
            });
            client.waitFor(mc -> hats.stream().allMatch(id -> mc.level.getEntity(id) instanceof ArmorStand)
                && wildlife.stream().allMatch(id -> mc.level.getEntity(id) != null)
                && FurVariants.coat(mc.level.getEntity(wildlife.get(1))).equals(FurVariants.SILVER_FOX)
                && FurVariants.coat(mc.level.getEntity(wildlife.get(3))).equals(FurVariants.WHITE_TIGER));
            client.runOnClient(mc -> {
                verifyHeadwearGeometry();
                var fox = (Fox)mc.level.getEntity(wildlife.get(1));
                var foxRenderer = mc.getEntityRenderDispatcher().getRenderer(fox);
                check(foxRenderer.createRenderState(fox, 0) instanceof FoxCoatRenderState state && state.silver,
                    "The native silver fox is rendered from the synchronized coat");
                var tiger = (WildAnimal)mc.level.getEntity(wildlife.get(3));
                var renderer = (WildAnimalRenderer)mc.getEntityRenderDispatcher().getRenderer(tiger);
                var whiteState = renderer.createRenderState(tiger, 0);
                check(renderer.getTextureLocation(whiteState).getPath().endsWith("white_tiger.png"),
                    "The rare tiger selects the white coat");
                var orangeTiger = (WildAnimal)mc.level.getEntity(wildlife.get(2));
                var orangeState = renderer.createRenderState(orangeTiger, 0);
                check(Math.abs(whiteState.scale - 1.2) < .001 && Math.abs(orangeState.scale - 1.2) < .001
                    && Math.abs(tiger.getBbWidth() - 1.5) < .001 && Math.abs(orangeTiger.getBbWidth() - 1.5) < .001,
                    "Both tiger coats render at 120% with the matching synchronized width");
                var rig = WildAnimalRenderer.Model.layer("tiger").bakeRoot();
                var body = rig.getChild("body");
                check(body.hasChild("shoulders") && body.hasChild("waist") && body.hasChild("rump")
                    && body.getChild("tail").getChild("middle").hasChild("tip")
                    && rig.getChild("right_hind_leg").hasChild("shank"),
                    "The revised shoulder, waist, articulated hind leg and tapered tail bake on the native client");
                check(halfWidth(rig.getChild("head")) - halfWidth(body.getChild("neck")) > .04F,
                    "The tiger head and neck sides are separated in the native baked mesh");
                check(Math.abs(halfWidth(body) - halfWidth(body.getChild("rump")) - .05F) < .001F,
                    "The two rear torso faces sit inside the ribcage instead of sharing its side planes");
            });
            captureIcons(client);
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var fox = player.level().getEntity(wildlife.get(1));
                fox.setNoGravity(true);
                fox.setPos(-1, 302.3, 12);
                player.teleportTo(-1, 301, 10);
            });
            client.waitTicks(8);
            aim(client, new Vec3(-1,302.75,11.7));
            client.takeScreenshot("2905-silver-fox-eyes");
            world.getServer().runOnServer(server -> {
                var fox = world.getConnection().getServerPlayer().level().getEntity(wildlife.get(1));
                fox.setPos(-1, 301, 12);
                fox.setNoGravity(false);
            });
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(8.4, 301, 2.85));
            client.waitTicks(8);
            aim(client, new Vec3(7.1, 302.55, 5));
            client.takeScreenshot("2905-panda-hat-and-fox-helmet");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(0, 301, 3));
            client.waitTicks(8);
            aim(client, new Vec3(2.2, 302.55, 5));
            client.takeScreenshot("2905-panda-helmet-side");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(.5, 301, -2.8));
            client.waitTicks(8);
            aim(client, new Vec3(.5,302.35,5));
            client.takeScreenshot("2902-trophy-headwear-lineup");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(-3.4, 301, .25));
            client.waitTicks(8);
            aim(client, new Vec3(-3.4,302.5,5));
            client.takeScreenshot("2902-fox-hats-front");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(-3.4, 301, 9));
            client.waitTicks(8);
            aim(client, new Vec3(-3.4,302.3,5));
            client.takeScreenshot("2902-fox-hats-centered-rear-tails");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(.8, 301, 1.1));
            client.waitTicks(8);
            aim(client, new Vec3(.8,302.5,5));
            client.takeScreenshot("2902-bear-helmet-covers");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(1.25, 301, 9.7));
            client.waitTicks(8);
            aim(client, new Vec3(1.25,302.5,5));
            client.takeScreenshot("2902-bear-helmet-covers-opposite");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(.5, 301, 5.7));
            client.waitTicks(8);
            aim(client, new Vec3(.3,302,12));
            client.takeScreenshot("2902-red-silver-fox-tiger-white-tiger");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.level().getEntity(wildlife.get(1)).setInvisible(true);
                player.level().getEntity(wildlife.get(3)).setInvisible(true);
                player.teleportTo(-2.4, 301, 13.6);
            });
            client.waitTicks(8);
            aim(client, new Vec3(1.6,301.82,12));
            client.takeScreenshot("2902-tiger-flank");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(-.9, 301, 13.3));
            client.waitTicks(8);
            aim(client, new Vec3(1.6,301.95,12.55));
            client.takeScreenshot("2906-tiger-rear-flank");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(2.3, 301, 8.5));
            client.waitTicks(8);
            aim(client, new Vec3(1.6,301.9,11.8));
            client.takeScreenshot("2902-tiger-face");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.level().getEntity(wildlife.get(2)).setInvisible(true);
                player.level().getEntity(wildlife.get(3)).setInvisible(false);
                player.teleportTo(8.8, 301, 11);
            });
            client.waitTicks(8);
            aim(client, new Vec3(4.2,301.82,12));
            client.takeScreenshot("2902-white-tiger-flank");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(4.9, 301, 8.5));
            client.waitTicks(8);
            aim(client, new Vec3(4.2,301.9,11.8));
            client.takeScreenshot("2902-white-tiger-face");
            world.getServer().runOnServer(server -> world.getConnection().getServerPlayer().teleportTo(6.65, 301, 10.45));
            client.waitTicks(8);
            aim(client, new Vec3(4.2,301.85,11.4));
            client.takeScreenshot("2903-white-tiger-neck-close");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                var tiger = player.level().getEntity(wildlife.get(2));
                var whiteTiger = player.level().getEntity(wildlife.get(3));
                tiger.setPos(1.6, 303.4, 12);
                whiteTiger.setPos(4.2, 303.4, 12);
                tiger.setNoGravity(true);
                whiteTiger.setNoGravity(true);
                tiger.setInvisible(false);
                whiteTiger.setInvisible(true);
                player.teleportTo(4.65, 301, 11.3);
            });
            client.waitTicks(8);
            aim(client, new Vec3(1.6,304,12));
            client.takeScreenshot("2903-tiger-belly");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.level().getEntity(wildlife.get(2)).setInvisible(true);
                player.level().getEntity(wildlife.get(3)).setInvisible(false);
                player.teleportTo(7.25, 301, 11.3);
            });
            client.waitTicks(8);
            aim(client, new Vec3(4.2,304,12));
            client.takeScreenshot("2903-white-tiger-belly");
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Fur.SILVER_FOX.hat()));
            });
            client.waitTicks(9);
            client.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            client.waitTicks(8);
            client.takeScreenshot("2902-player-silver-fox-hat-rear");
            client.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            world.getServer().runOnServer(server -> {
                var player = world.getConnection().getServerPlayer();
                player.setGameMode(GameType.SURVIVAL);
                player.getInventory().clearContent();
                player.getInventory().setItem(0, new ItemStack(Items.IRON_HELMET));
                player.getInventory().setItem(1, new ItemStack(Fur.SILVER_FOX.material()));
                player.getInventory().setItem(2, new ItemStack(dev.primitivesurvival.ModItems.RESIN, 2));
                player.inventoryMenu.broadcastChanges();
            });
            client.waitFor(mc -> !mc.player.getAbilities().instabuild);
            Bread2852ClientTest.inventory(client);
            client.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("모피 모자"));
            client.clickScreenButton("모피 모자");
            client.waitFor(mc -> mc.player.inventoryMenu.getResultSlot().getItem().is(Fur.SILVER_FOX.hat()));
            client.takeScreenshot("2906-one-fur-hat-recipe");
            Bread2852ClientTest.take(client, 0);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().getNonEquipmentItems()
                .stream().anyMatch(stack -> stack.is(Fur.SILVER_FOX.hat())));
            client.runOnClient(mc -> mc.gui.screen().children().stream().filter(EditBox.class::isInstance)
                .map(EditBox.class::cast).findFirst().orElseThrow().setValue("투구 장식"));
            client.clickScreenButton("투구 장식");
            client.waitFor(mc -> InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog()
                && TrophyFurs.hide(mc.player.inventoryMenu.getResultSlot().getItem()).equals("silver_fox"));
            client.takeScreenshot("2905-fox-helmet-recipe");
            Bread2852ClientTest.take(client, 0);
            world.getServer().waitFor(server -> world.getConnection().getServerPlayer().getInventory().getNonEquipmentItems()
                .stream().anyMatch(stack -> TrophyFurs.hide(stack).equals("silver_fox")));
            Bread2852ClientTest.close(client);
            var voices = new CopyOnWriteArrayList<String>();
            SoundEventListener listener = (sound, event, range) -> {
                if (Math.abs(sound.getX() - 8) < .2 && Math.abs(sound.getZ() - 10) < .2) {
                    voices.add(sound.getIdentifier().getPath());
                }
            };
            client.runOnClient(mc -> mc.getSoundManager().addListener(listener));
            try {
                var vocalTiger = new AtomicReference<WildAnimal>();
                world.getServer().runOnServer(server -> {
                    var level = world.getConnection().getServerPlayer().level();
                    level.getEntity(wildlife.get(2)).setSilent(true);
                    level.getEntity(wildlife.get(3)).setSilent(true);
                    var tiger = Wildlife.TYPES.get("tiger").create(level, EntitySpawnReason.COMMAND);
                    tiger.setPos(8,301,10);
                    tiger.setNoAi(true);
                    tiger.ambientSoundTime = -1000;
                    level.addFreshEntity(tiger);
                    vocalTiger.set(tiger);
                    requestTigerWarning(tiger);
                    requestTigerWarning(tiger);
                    tiger.playAmbientSound();
                });
                client.waitFor(mc -> !voices.isEmpty());
                client.waitTicks(8);
                check(voices.equals(List.of("entity.ravager.roar")), "A tiger warning plays one roar and blocks a simultaneous idle call");
                client.waitTicks(240);
                world.getServer().runOnServer(server -> {
                    vocalTiger.get().playAmbientSound();
                    vocalTiger.get().playAmbientSound();
                });
                client.waitFor(mc -> voices.size() >= 2);
                client.waitTicks(8);
                check(voices.equals(List.of("entity.ravager.roar", "entity.ravager.ambient")),
                    "Idle calls resume after the shared cooldown without a cow sound or duplicate call");
            } finally {
                client.runOnClient(mc -> mc.getSoundManager().removeListener(listener));
            }
        }
    }
}
