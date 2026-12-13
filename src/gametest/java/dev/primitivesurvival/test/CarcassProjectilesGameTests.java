package dev.primitivesurvival.test;

import dev.primitivesurvival.carcass.Carcasses;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassProjectile;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.combat.JavelinEntity;
import dev.primitivesurvival.entities.Wildlife;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

public final class CarcassProjectilesGameTests {
    @GameTest
    public void lethalJavelinKeepsItsLivingImpactOnTheFirstTickAndAfterReload(GameTestHelper h) {
        var level = h.getLevel();
        var player = Bread2851GameTests.player(h);
        var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setNoAi(true);
        cow.setHealth(1);
        cow.setPos(h.absoluteVec(new Vec3(2, 150, 2)));
        level.addFreshEntity(cow);
        var javelin = new JavelinEntity(level, player, new ItemStack(Items.WOODEN_SPEAR));
        var impactHeight = cow.getBbHeight() * .85;
        javelin.setPos(cow.position().add(.2, impactHeight, -3));
        javelin.shoot(0, 0, 1, 2, 0);
        level.addFreshEntity(javelin);
        for (int tick = 0; tick < 4 && cow.isAlive(); tick++) javelin.tick();

        var carcasses = level.getEntitiesOfClass(CarcassEntity.class, cow.getBoundingBox().inflate(4),
            body -> cow.getUUID().equals(body.source()));
        h.assertTrue(!cow.isAlive() && carcasses.size() == 1, "The javelin itself creates the carcass");
        var carcass = carcasses.getFirst();
        var shaft = (CarcassProjectile) (AbstractArrow) javelin;
        h.assertTrue(carcass.getUUID().equals(shaft.primitive$lodgedTarget()), "The lethal hit attaches to the carcass immediately");
        var impact = shaft.primitive$impact();
        h.assertTrue(impact != null && !impact.alreadyCarcass() && impact.point().y > impactHeight - .2
            && impact.direction().z > .95, "The original high impact and incoming direction survive the fall");
        var reloaded = (CarcassProjectile) (AbstractArrow) Mercenary288Cases.reload(javelin);
        h.assertTrue(carcass.getUUID().equals(reloaded.primitive$lodgedTarget()) && impact.equals(reloaded.primitive$impact()),
            "The original impact and the carcass host survive entity save and reload");
        carcass.discard();
        h.succeed();
    }

    @GameTest
    public void arrowAndJavelinHitTheCarcassAndStayWithItThroughSaveAndMovement(GameTestHelper h) {
        var level = h.getLevel();
        var player = Bread2851GameTests.player(h);
        var spear = new ItemStack(Items.WOODEN_SPEAR);
        spear.setDamageValue(8);
        spear.set(DataComponents.CUSTOM_NAME, Component.literal("Recover this spear"));
        var arrow = EntityTypes.ARROW.create(level, EntitySpawnReason.COMMAND);
        arrow.setOwner(player);
        var javelin = new JavelinEntity(level, player, spear);

        testLodging(h, player, arrow, new Vec3(2, 150, 2));
        testLodging(h, player, javelin, new Vec3(12, 150, 2));
        var poison = (ArrowItem) Archery.POISON_ARROW;
        var poisonArrow = poison.createArrow(level, new ItemStack(poison), player, new ItemStack(Archery.LONGBOW));
        testLodging(h, player, poisonArrow, new Vec3(7, 150, 2));
        h.assertTrue(player.getInventory().contains(stack -> stack.is(Items.ARROW))
            && player.getInventory().contains(stack -> ItemStack.matches(stack, spear)), "Native pickup returns exactly the original projectiles");
        h.assertTrue(player.getInventory().countItem(Archery.ARROW)==1 && player.getInventory().countItem(poison)==0,
            "Recovery from a carcass returns one ordinary stone arrow");
        h.succeed();
    }

    @GameTest
    public void projectilesFollowLivingTargetsAndRemainRecoverableAfterDeath(GameTestHelper h) {
        var level = h.getLevel();
        var player = Bread2851GameTests.player(h);
        player.setPos(h.absoluteVec(new Vec3(2, 150, -5)));
        level.addNewPlayer(player);
        try {
            var arrow = EntityTypes.ARROW.create(level, EntitySpawnReason.COMMAND);
            arrow.setOwner(player);
            var bull = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
            bull.setPos(h.absoluteVec(new Vec3(2, 150, 2)));
            bull.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            bull.setHealth(100);
            bull.setNoAi(true);
            level.addFreshEntity(bull);
            hitLiving(h, arrow, bull);
            var arrowPos = arrow.position();
            bull.setPos(bull.position().add(1, 0, 0));
            arrow.tick();
            h.assertTrue(arrow.position().distanceToSqr(arrowPos.add(1, 0, 0)) < 1e-8, "Arrow follows a moving living animal");
            player.setPos(arrow.position().add(0, -.5, -1.25));
            for (int tick = 0; tick < 9 && !arrow.isRemoved(); tick++) arrow.tick();
            h.assertTrue(bull.isAlive() && arrow.isRemoved() && player.getInventory().contains(s -> s.is(Items.ARROW)),
                "Approaching a lodged arrow recovers it while the animal is alive");

            player.setPos(h.absoluteVec(new Vec3(6, 150, -5)));
            bull.setInvulnerableTime(0);
            bull.damageCooldownTime = 0;
            bull.setHealth(bull.getMaxHealth());
            var spear = new ItemStack(Items.WOODEN_SPEAR);
            var javelin = new JavelinEntity(level, player, spear);
            hitLiving(h, javelin, bull);
            bull.hurtServer(level, bull.damageSources().genericKill(), 1_000);
            var corpses = level.getEntitiesOfClass(dev.primitivesurvival.carcass.CarcassEntity.class,
                new AABB(bull.blockPosition()).inflate(4), body -> bull.getUUID().equals(body.source()));
            h.assertTrue(corpses.size() == 1, "Actual death creates the matching carcass");
            var corpse = corpses.getFirst();
            for (int tick = 0; tick < 9; tick++) javelin.tick();
            h.assertTrue(!javelin.isRemoved() && corpse.getBoundingBox().inflate(.15).contains(javelin.position()), "Javelin transfers to the lying carcass");
            player.setPos(javelin.position().add(0, -.4, -1.25));
            javelin.tick();
            h.assertTrue(javelin.isRemoved() && player.getInventory().contains(s -> ItemStack.matches(s, spear)),
                "Approaching the carcass recovers the same thrown spear");
            corpse.discard();
        } finally {
            level.removePlayerImmediately(player, RemovalReason.DISCARDED);
        }
        h.succeed();
    }

    private static void hitLiving(GameTestHelper h, AbstractArrow projectile, net.minecraft.world.entity.LivingEntity target) {
        var center = target.getBoundingBox().getCenter();
        var health = target.getHealth();
        projectile.setPos(center.add(0, 0, -3));
        projectile.shoot(0, 0, 1, 2, 0);
        h.getLevel().addFreshEntity(projectile);
        for (int tick = 0; tick < 4; tick++) projectile.tick();
        h.assertTrue(target.isAlive() && target.getHealth() < health && !projectile.isRemoved() && projectile.getDeltaMovement().lengthSqr() == 0,
            projectile.getType() + " live impact: health=" + health + " to " + target.getHealth() + " removed=" + projectile.isRemoved()
                + " motion=" + projectile.getDeltaMovement() + " position=" + projectile.position() + " target=" + target.getBoundingBox());
    }

    private static void testLodging(GameTestHelper h, Player player, AbstractArrow projectile, Vec3 localPosition) {
        var level = h.getLevel();
        var body = Carcasses.TYPE.create(level, EntitySpawnReason.COMMAND);
        body.expires = level.getGameTime() + 1000;
        body.setPos(h.absoluteVec(localPosition));
        level.addFreshEntity(body);
        var center = body.getBoundingBox().getCenter();
        projectile.setPos(center.add(0, 0, -3));
        projectile.shoot(0, 0, 1, 2, 0);
        level.addFreshEntity(projectile);
        for (int tick = 0; tick < 4; tick++) projectile.tick();
        var hit = projectile.position();
        h.assertTrue(body.getBoundingBox().inflate(.06).contains(hit) && projectile.getDeltaMovement().lengthSqr() == 0,
            "A real projectile ray hits the carcass and stops there");
        var saved = Mercenary288Cases.reload(projectile);
        projectile.discard();
        var shift = new Vec3(1.25, .5, 0);
        body.setPos(body.position().add(shift));
        for (int tick = 0; tick < 8; tick++) saved.tick();
        h.assertTrue(saved.position().distanceToSqr(hit.add(shift)) < 1e-8 && saved.getDeltaMovement().lengthSqr() == 0,
            "The reloaded projectile stays lodged and follows carcass movement");
        saved.playerTouch(player);
        h.assertTrue(saved.isRemoved(), "The lodged projectile is still recoverable through native pickup");
        body.discard();
    }

    @GameTest
    public void oldAurochsAdoptsTheNewDefaultSpeed(GameTestHelper h) {
        var animal = Wildlife.TYPES.get("aurochs").create(h.getLevel(), EntitySpawnReason.COMMAND);
        h.assertTrue(animal.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) == .30, "New aurochs has base speed 0.30");
        animal.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.25);
        var reloaded = Mercenary288Cases.reload(animal);
        h.assertTrue(reloaded.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) == .30, "Saved 0.25 default migrates to 0.30");
        animal.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.35);
        h.assertTrue(Mercenary288Cases.reload(animal).getAttributeBaseValue(Attributes.MOVEMENT_SPEED) == .35, "Explicit custom speed survives load");
        h.succeed();
    }
}
