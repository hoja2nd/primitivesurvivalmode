package dev.primitivesurvival.client;

import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassProjectile;
import dev.primitivesurvival.carcass.ProjectileImpact;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.combat.JavelinEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;

public final class LodgedProjectiles {
    private static ClientLevel level;
    private static final Map<UUID, LivingEntity> HOSTS = new HashMap<>();
    private static final Map<AbstractArrow, Tracked> PROJECTILES = new HashMap<>();
    private static final Map<UUID, List<Tracked>> LODGED = new HashMap<>();

    public interface Carrier {
        Frame primitive$projectiles();
        void primitive$projectiles(Frame frame);
    }

    public record Frame(List<Visible> projectiles, boolean carcass, float floorOffset, boolean supine,
                        LivingEntityRenderState livingReference) {}

    public record Visible(Tracked tracked, ItemStackRenderState item, boolean javelin, boolean spectral, boolean tipped) {}

    public static final class Tracked {
        private final AbstractArrow entity;
        private UUID target;
        ProjectileImpact impact;
        ModelSurface.Anchor anchor;

        private Tracked(AbstractArrow entity) {
            this.entity = entity;
        }

        public ModelSurface.Anchor anchor() {
            return anchor;
        }
    }

    public static void initialize() {
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            enterLevel(world);
            if (entity instanceof LivingEntity living) HOSTS.put(entity.getUUID(), living);
            if (entity instanceof AbstractArrow arrow && (arrow instanceof JavelinEntity || arrow instanceof Archery.StoneArrow
                || Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(arrow) instanceof ArrowRenderer)) {
                PROJECTILES.put(arrow, new Tracked(arrow));
            }
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world == level) {
                HOSTS.remove(entity.getUUID(), entity);
                PROJECTILES.remove(entity);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            enterLevel(client.level);
            LODGED.clear();
            for (var tracked : PROJECTILES.values()) {
                var projectile = (CarcassProjectile) tracked.entity;
                var target = projectile.primitive$lodgedTarget();
                var impact = projectile.primitive$impact();
                tracked.target = target;
                if (impact == null) {
                    tracked.anchor = null;
                    tracked.impact = null;
                } else {
                    // A change of host on death retains the same local surface anchor.
                    if (!impact.equals(tracked.impact)) tracked.anchor = null;
                    tracked.impact = impact;
                    LODGED.computeIfAbsent(target, key -> new ArrayList<>()).add(tracked);
                }
            }
        });
    }

    private static void enterLevel(ClientLevel current) {
        if (current == level) return;
        level = current;
        HOSTS.clear();
        PROJECTILES.clear();
        LODGED.clear();
    }

    public static boolean renderOnHost(Entity entity) {
        if (!(entity instanceof AbstractArrow arrow)) return false;
        var tracked = PROJECTILES.get(arrow);
        if (tracked == null || tracked.target == null) return false;
        Entity host = HOSTS.get(tracked.target);
        if (host instanceof CarcassEntity body) host = body.clientVisual();
        return host != null && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(host) instanceof LivingEntityRenderer;
    }

    public static void extract(LivingEntity host, LivingEntityRenderState state) {
        extract(host, state, 0, false, 0);
    }

    public static void extract(LivingEntity host, LivingEntityRenderState state, float floorOffset, boolean supine, float tick) {
        var carrier = (Carrier) state;
        var attached = LODGED.get(host.getUUID());
        if (attached == null) {
            carrier.primitive$projectiles(null);
            return;
        }
        var visible = new ArrayList<Visible>(attached.size());
        for (var tracked : attached) {
            var projectile = tracked.entity;
            if (projectile.isRemoved()) continue;
            var item = switch (projectile) {
                case JavelinEntity javelin -> JavelinRenderer.lodgedItem(javelin);
                case Archery.StoneArrow arrow -> StoneArrowRenderer.lodgedItem(arrow);
                default -> null;
            };
            visible.add(new Visible(tracked, item, projectile instanceof JavelinEntity,
                projectile instanceof SpectralArrow, projectile instanceof Arrow arrow && arrow.getColor() != -1));
        }
        LivingEntityRenderState livingReference = null;
        if (host instanceof CarcassEntity body && visible.stream().anyMatch(v -> v.tracked().anchor == null
            && !v.tracked().impact.alreadyCarcass())) {
            var source = HOSTS.get(body.source());
            if (source != null && Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(source, tick)
                instanceof LivingEntityRenderState living && living.getClass() == state.getClass()) {
                livingReference = living;
            }
        }
        carrier.primitive$projectiles(new Frame(List.copyOf(visible), host instanceof CarcassEntity, floorOffset, supine, livingReference));
    }
}
