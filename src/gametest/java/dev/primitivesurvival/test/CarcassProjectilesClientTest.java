package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassProjectile;
import dev.primitivesurvival.client.LodgedProjectiles;
import dev.primitivesurvival.client.InventoryRecipeBook;
import dev.primitivesurvival.client.ModelSurface;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.combat.JavelinEntity;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.Model;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class CarcassProjectilesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var arrow = new AtomicReference<AbstractArrow>();
        var javelin = new AtomicReference<JavelinEntity>();
        var first = new AtomicReference<Cow>();
        var second = new AtomicReference<Cow>();
        var lethal = new AtomicReference<JavelinEntity>();
        var victim = new AtomicReference<Cow>();
        var lethalBody = new AtomicReference<CarcassEntity>();
        var direct = new AtomicReference<JavelinEntity>();
        try (var world = context.worldBuilder().adjustSettings(ui -> {
            ui.setName("Recoverable projectiles in living animals and carcasses");
            ui.setSeed("42");
            ui.setDifficulty(Difficulty.PEACEFUL);
        }).create()) {
            world.getConnection().waitForChunksRender();
            Consumer<Consumer<ServerPlayer>> onServer = action -> world.getServer().runOnServer(server -> action.accept(world.getConnection().getServerPlayer()));
            onServer.accept(player -> {
                player.setGameMode(GameType.SURVIVAL);
                dev.primitivesurvival.appearance.PlayerAppearance.accept(player, dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT);
                player.getInventory().clearContent();
                var level = player.level();
                for (var pos : BlockPos.betweenClosed(-10, 220, -6, 10, 220, 13)) level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
                player.teleportTo(.5, 221, .5);
                first.set(cow(player, -1.5));
                second.set(cow(player, 2.5));
                arrow.set(EntityTypes.ARROW.create(level, EntitySpawnReason.COMMAND));
                arrow.get().setOwner(player);
                javelin.set(new JavelinEntity(level, player, new ItemStack(Items.WOODEN_SPEAR)));
                shoot(first.get(), arrow.get(), 0, .5);
                // At this height the outside corner of the cow hitbox has no model geometry.
                shoot(second.get(), javelin.get(), .43, .94);
            });
            world.getServer().waitFor(server -> first.get().isAlive() && second.get().isAlive() && stopped(arrow.get()) && stopped(javelin.get()));
            context.waitFor(mc -> mc.level.getEntity(arrow.get().getId()) instanceof AbstractArrow a && stopped(a)
                && mc.level.getEntity(javelin.get().getId()) instanceof JavelinEntity j && j.lodged());
            Revision2838ClientTest.aim(context, new Vec3(.5, 221.8, 6.5));
            var liveAnchor = new AtomicReference<ModelSurface.Anchor>();
            context.waitFor(mc -> {
                if (mc.level.getEntity(second.get().getId()) instanceof LivingEntity living) {
                    liveAnchor.set(anchor(living));
                }
                return liveAnchor.get() != null;
            });
            context.takeScreenshot("2874-projectiles-on-living-models");
            onServer.accept(player -> {
                first.get().getAttribute(Attributes.SCALE).setBaseValue(1.7);
                second.get().getAttribute(Attributes.SCALE).setBaseValue(1.7);
            });
            context.waitFor(mc -> mc.level.getEntity(first.get().getId()) instanceof LivingEntity a && a.getScale() > 1.6F
                && mc.level.getEntity(second.get().getId()) instanceof LivingEntity b && b.getScale() > 1.6F);
            context.runOnClient(mc -> {
                var a = (LivingEntity) mc.level.getEntity(first.get().getId());
                var b = (LivingEntity) mc.level.getEntity(second.get().getId());
                var dispatcher = mc.getEntityRenderDispatcher();
                var arrowRender = submit(dispatcher.getRenderer(a), a);
                var javelinRender = submit(dispatcher.getRenderer(b), b);
                checkScale(arrowRender.arrow, 1, "arrow");
                checkScale(javelinRender.item, 2, "javelin");
            });
            context.takeScreenshot("2875-projectile-size-on-larger-animals");
            onServer.accept(player -> {
                first.get().getAttribute(Attributes.SCALE).setBaseValue(1);
                second.get().getAttribute(Attributes.SCALE).setBaseValue(1);
            });
            onServer.accept(player -> {
                second.get().setPos(second.get().position().add(.85, 0, 0));
                second.get().setYRot(80);
                second.get().setYHeadRot(80);
                second.get().setYBodyRot(80);
                second.get().setDeltaMovement(.23, 0, 0);
            });
            context.waitFor(mc -> mc.level.getEntity(second.get().getId()) instanceof LivingEntity living
                && living.getX() > 3 && liveAnchor.get().equals(anchor(living)));
            context.takeScreenshot("2874-javelin-after-movement-and-turn");

            onServer.accept(player -> player.teleportTo(arrow.get().getX(), 221, arrow.get().getZ() - 1));
            context.waitFor(mc -> mc.player.getInventory().countItem(Items.ARROW) == 1);
            onServer.accept(player -> {
                if (!first.get().isAlive() || !arrow.get().isRemoved()) throw new AssertionError("Walking close recovers the arrow from a live animal");
                player.teleportTo(.5, 221, .5);
                second.get().hurtServer(player.level(), second.get().damageSources().genericKill(), 1_000);
            });
            var bounds = new AABB(-8, 220, 4, 10, 224, 10);
            context.waitFor(mc -> !mc.level.getEntitiesOfClass(CarcassEntity.class, bounds).isEmpty()
                && mc.level.getEntity(javelin.get().getId()) instanceof JavelinEntity j && j.lodged() && j.getY() < 221.8);
            context.waitFor(mc -> mc.level.getEntitiesOfClass(CarcassEntity.class, bounds).stream()
                .anyMatch(body -> liveAnchor.get().equals(anchor(body))));
            Revision2838ClientTest.aim(context, new Vec3(2.8, 221.4, 6.5));
            context.takeScreenshot("2874-javelin-after-carcass-transfer");
            onServer.accept(player -> player.teleportTo(javelin.get().getX(), 221, javelin.get().getZ() - 1));
            context.waitFor(mc -> mc.player.getInventory().countItem(Items.WOODEN_SPEAR) == 1);

            onServer.accept(player -> {
                player.teleportTo(-3, 221, .5);
                victim.set(cow(player, -4));
                victim.get().setHealth(1);
                lethal.set(new JavelinEntity(player.level(), player, new ItemStack(Items.WOODEN_SPEAR)));
                shoot(victim.get(), lethal.get(), .2, .85);
            });
            world.getServer().waitFor(server -> !victim.get().isAlive() && stopped(lethal.get()));
            onServer.accept(player -> {
                var host = ((CarcassProjectile) (AbstractArrow) lethal.get()).primitive$lodgedTarget();
                if (!(player.level().getEntity(host) instanceof CarcassEntity body))
                    throw new AssertionError("The lethal javelin should target its new carcass");
                lethalBody.set(body);
            });
            context.waitFor(mc -> Math.abs(mc.player.getX() + 3) < .1
                && mc.level.getEntity(lethalBody.get().getId()) instanceof CarcassEntity);
            Revision2838ClientTest.aim(context, new Vec3(-4, 221.3, 6.5));
            context.waitFor(mc -> {
                if (!(mc.level.getEntity(lethal.get().getId()) instanceof JavelinEntity javelinEntity)) return false;
                var projectile = (CarcassProjectile) (AbstractArrow) javelinEntity;
                return projectile.primitive$impact() != null && !projectile.primitive$impact().alreadyCarcass()
                    && lethalBody.get().getUUID().equals(projectile.primitive$lodgedTarget());
            });
            context.waitFor(mc -> mc.level.getEntity(lethalBody.get().getId()) instanceof CarcassEntity body && anchor(body) != null);
            context.waitTicks(23);
            context.takeScreenshot("2874-lethal-javelin-on-carcass-model");
            onServer.accept(player -> {
                var body = lethalBody.get();
                var projectile = new JavelinEntity(player.level(), player, new ItemStack(Items.WOODEN_SPEAR));
                projectile.setPos(body.getBoundingBox().getCenter().add(0, .08, -2.5));
                projectile.shoot(0, 0, 1, 2, 0);
                player.level().addFreshEntity(projectile);
                direct.set(projectile);
            });
            context.waitFor(mc -> {
                if (!(mc.level.getEntity(direct.get().getId()) instanceof AbstractArrow projectile)
                    || !(mc.level.getEntity(lethalBody.get().getId()) instanceof CarcassEntity body)) return false;
                var impact = ((CarcassProjectile) projectile).primitive$impact();
                var frame = frame(body);
                return impact != null && impact.alreadyCarcass() && frame != null
                    && frame.projectiles().stream().filter(v -> v.tracked().anchor() != null).count() == 2;
            });
            context.takeScreenshot("2874-two-javelins-penetrate-carcass");
            poisonArrowPickup(context, onServer);
            tackleBook(context);
        }
        PrimitiveSurvival.LOGGER.info("LODGED_PROJECTILES_CLIENT_OK fixedWeaponSize=true movingAnchor=true sameCorpseAnchor=true lethalAnchor=true directCorpseAnchor=true proximityPickup=true");
    }

    private static void tackleBook(ClientGameTestContext context) {
        Bread2852ClientTest.inventory(context);
        context.waitFor(mc -> InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasCatalog());
        context.runOnClient(mc -> InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).select("primitive_survival:attach_fishing_tackle"));
        context.waitFor(mc -> InventoryRecipeBook.get((InventoryScreen)mc.gui.screen()).hasGhostPreview());
        context.takeScreenshot("2890-tackle-preview-one");
        context.waitTicks(20);
        context.takeScreenshot("2890-tackle-preview-two");
        context.waitTicks(20);
        context.takeScreenshot("2890-tackle-preview-three");
        Bread2852ClientTest.close(context);
    }

    private static void poisonArrowPickup(ClientGameTestContext context, Consumer<Consumer<ServerPlayer>> onServer) {
        var arrow = new AtomicReference<Archery.StoneArrow>();
        var target = new AtomicReference<Cow>();
        onServer.accept(player -> {
            player.teleportTo(-8, 221, .5);
            target.set(cow(player, -8));
            var ammo = (ArrowItem) Archery.POISON_ARROW;
            arrow.set((Archery.StoneArrow) ammo.createArrow(player.level(), new ItemStack(ammo), player, new ItemStack(Archery.LONGBOW)));
            shoot(target.get(), arrow.get(), 0, .5);
        });
        context.waitFor(mc -> mc.level.getEntity(arrow.get().getId()) instanceof Archery.StoneArrow fired
            && stopped(fired) && fired.getItem().is(Archery.POISON_ARROW));
        Revision2838ClientTest.aim(context, new Vec3(-8, 221.7, 6.5));
        context.takeScreenshot("2889-poison-arrow-before-recovery");
        onServer.accept(player -> {
            var effect = target.get().getEffect(MobEffects.POISON);
            if (effect == null || effect.getAmplifier() != 1) throw new AssertionError("The recovered projectile first hit with Poison II");
            player.teleportTo(arrow.get().getX(), 221, arrow.get().getZ() - 1);
        });
        context.waitFor(mc -> mc.player.getInventory().countItem(Archery.ARROW)==1);
        onServer.accept(player -> {
            if (!arrow.get().isRemoved() || player.getInventory().countItem(Archery.POISON_ARROW)!=0) {
                throw new AssertionError("Nearby pickup returns the ordinary stone arrow exactly once");
            }
        });
        PrimitiveSurvival.LOGGER.info("POISON_ARROW_RECOVERY_CLIENT_OK poisonOnHit=true stoneArrowOnPickup=true");
    }

    @SuppressWarnings("unchecked")
    private static <T extends Entity, S extends EntityRenderState> WeaponPoses submit(EntityRenderer<T, S> renderer, LivingEntity target) {
        var result = new WeaponPoses();
        renderer.submit(renderer.createRenderState((T) target, 1), new PoseStack(), result, new CameraRenderState());
        return result;
    }

    private static void checkScale(Vector3f scale, float expected, String weapon) {
        if (scale == null || scale.distance(expected, expected, expected) > .001) {
            throw new AssertionError(weapon + " must keep its own rendered scale " + expected + " on a 170% animal, got " + scale);
        }
    }

    private static final class WeaponPoses extends SubmitNodeStorage {
        private Vector3f item;
        private Vector3f arrow;

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type,
                                    int light, int overlay, int tint, UvMapping mapping, int outline) {
            if (model instanceof ArrowModel) arrow = pose.last().pose().getScale(new Vector3f());
        }

        @Override
        public void submitItem(PoseStack pose, ItemDisplayContext display, int light, int overlay,
                               int outline, int[] tints, ItemQuads quads, ItemStackRenderState.FoilType foil) {
            item = pose.last().pose().getScale(new Vector3f());
        }
    }

    private static Cow cow(ServerPlayer player, double x) {
        var cow = EntityTypes.COW.create(player.level(), EntitySpawnReason.COMMAND);
        cow.setPos(x, 221, 6.5);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        cow.setHealth(100);
        cow.setNoAi(true);
        player.level().addFreshEntity(cow);
        return cow;
    }

    private static ModelSurface.Anchor anchor(LivingEntity host) {
        var frame = frame(host);
        return frame == null || frame.projectiles().isEmpty() ? null : frame.projectiles().getFirst().tracked().anchor();
    }

    private static LodgedProjectiles.Frame frame(LivingEntity host) {
        var state = new LivingEntityRenderState();
        LodgedProjectiles.extract(host, state);
        return ((LodgedProjectiles.Carrier) state).primitive$projectiles();
    }

    private static void shoot(Cow cow, AbstractArrow projectile, double x, double heightFraction) {
        projectile.setPos(cow.position().add(x, cow.getBbHeight() * heightFraction, -3));
        projectile.shoot(0, 0, 1, 2, 0);
        cow.level().addFreshEntity(projectile);
    }

    private static boolean stopped(AbstractArrow arrow) {
        return !arrow.isRemoved() && arrow.getDeltaMovement().lengthSqr() == 0;
    }
}
