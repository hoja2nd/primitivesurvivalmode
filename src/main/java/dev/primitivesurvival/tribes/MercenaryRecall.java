package dev.primitivesurvival.tribes;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class MercenaryRecall {
    private static final int DISTANCE = 16, INTERVAL = 10, TICKET_TICKS = 100;
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};
    private static final Map<MinecraftServer, Map<UUID, Search>> SEARCHES = new IdentityHashMap<>();
    private static TicketType sourceTicket;

    private record Source(ChunkPos chunk, int radius) {
        boolean entitiesLoaded(ServerLevel level) {
            return ChunkPos.rangeClosed(chunk, radius).allMatch(at -> level.areEntitiesLoaded(at.pack()));
        }
    }

    private static final class Search {
        final ServerLevel level;
        final Source source;
        int requestedAt;
        boolean finished;

        Search(ServerLevel level, Source source, int now) {
            this.level = level;
            this.source = source;
            if (source == null) finished = true;
            else request(now);
        }

        void request(int now) {
            level.getChunkSource().addTicketWithRadius(sourceTicket, source.chunk(), source.radius());
            requestedAt = now;
        }

        void check(int now) {
            if (finished) return;
            if (source.entitiesLoaded(level)) finished = true;
            else if (now - requestedAt >= TICKET_TICKS) request(now);
        }
    }

    static void initialize() {
        MercenaryView.initialize();
        sourceTicket = Registry.register(BuiltInRegistries.TICKET_TYPE, Identifier.parse("primitive_survival:mercenary_recall"),
            new TicketType(TICKET_TICKS, TicketType.FLAG_LOADING | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED));
        ServerTickEvents.END_SERVER_TICK.register(MercenaryRecall::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(SEARCHES::remove);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % INTERVAL != 0) return;
        var roster = MercenaryRoster.get(server.overworld());
        var searches = SEARCHES.computeIfAbsent(server, key -> new HashMap<>());
        var missing = new HashSet<UUID>();
        for (var owner : server.getPlayerList().getPlayers()) {
            if (owner.isRemoved() || !owner.isAlive() || owner.isSpectator() || owner.isSleeping()) continue;
            var level = owner.level();
            for (var uuid : roster.mercenaries(owner.getUUID())) {
                if (level.getEntity(uuid) instanceof TribeNpc npc) {
                    recall(npc, owner, roster);
                    continue;
                }
                // A loaded entity is authoritative even if the last chunk in the roster is stale.
                var location = roster.location(uuid);
                ServerLevel sourceLevel = null;
                Source source = null;
                TribeNpc found = null;
                for (var candidate : server.getAllLevels()) {
                    if (candidate != level && candidate.getEntity(uuid) instanceof TribeNpc npc) {
                        found = npc;
                        break;
                    }
                    if (location != null && location.dimension().equals(candidate.dimension().identifier())) {
                        sourceLevel = candidate;
                        source = new Source(location.chunk(), 0);
                    }
                }
                if (found != null) {
                    recall(found, owner, roster);
                    continue;
                }
                var search = searches.get(uuid);
                if (location == null && search == null) {
                    // UUID-only rosters predate dimension tracking. Look up the camp only once.
                    for (var candidate : server.getAllLevels()) {
                        var camp = CampLedger.get(candidate).livingMemberCamp(candidate, uuid);
                        if (camp == null) continue;
                        sourceLevel = candidate;
                        source = new Source(ChunkPos.containing(camp.home()), 1);
                        break;
                    }
                }
                if (location != null && sourceLevel == null) continue;
                missing.add(uuid);
                if (search == null || location != null && (search.level != sourceLevel || !source.equals(search.source))) {
                    searches.put(uuid, new Search(sourceLevel, source, now));
                } else search.check(now);
            }
        }
        searches.keySet().retainAll(missing);
    }

    static void recall(TribeNpc npc, ServerPlayer owner, MercenaryRoster roster) {
        if (owner.isRemoved() || !owner.isAlive() || owner.isSpectator() || owner.isSleeping()
            || !npc.isAlive() || !owner.getUUID().equals(npc.employer())
            || !roster.active(npc.getUUID(),owner.getUUID()) || MercenaryRoster.ambiguous(npc)) return;
        var world = owner.level();
        boolean crossing = npc.level() != world;
        if (!crossing && npc.distanceToSqr(owner) <= DISTANCE * DISTANCE) {
            roster.remember(npc, world);
            return;
        }
        Vec3 position = landing(npc, owner, true);
        // Small portal ledges and the End platform may only have visible free space.
        if (crossing && position == null) position = landing(npc, owner, false);
        if (position == null) return;
        if (crossing) {
            if (npc.isVehicle()) return;
            var arrived = npc.teleport(new TeleportTransition(world, position, Vec3.ZERO,
                owner.getYRot(), 0, TeleportTransition.DO_NOTHING));
            if (!(arrived instanceof TribeNpc moved)) return;
            npc = moved;
            npc.setPortalCooldown();
            npc.mercenary.rememberOwner(owner);
        } else {
            npc.teleportTo(position.x, position.y, position.z);
        }
        npc.getNavigation().stop();
        npc.getMoveControl().setWait();
        npc.setDeltaMovement(Vec3.ZERO);
        npc.resetFallDistance();
        npc.setTarget(null);
        roster.remember(npc, world);
    }

    private static boolean unsafe(BlockState state) {
        return !state.getFluidState().isEmpty() || state.is(BlockTags.PORTALS) || EscapeCampfireGoal.hot(state)
            || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW)
            || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE);
    }

    private static Vec3 landing(TribeNpc npc, ServerPlayer owner, boolean hidden) {
        var world = owner.level();
        var forward = owner.getLookAngle();
        var camera = owner.getEyePosition();
        int mode = MercenaryView.mode(owner);
        if (mode == MercenaryView.THIRD_PERSON_FRONT) forward = forward.scale(-1);
        if (mode != MercenaryView.FIRST_PERSON) {
            double zoom = owner.getScale() * owner.getAttributeValue(Attributes.CAMERA_DISTANCE);
            if (owner.getVehicle() instanceof LivingEntity mount) {
                zoom = Math.max(zoom, mount.getScale() * mount.getAttributeValue(Attributes.CAMERA_DISTANCE));
            }
            // Using the full zoom also covers the camera moving closer when a wall clips its view.
            camera = camera.subtract(forward.scale(zoom));
        }

        var origin = owner.blockPosition();
        for (int radius = hidden ? 2 : 1; radius <= 6; radius++) {
            for (int dy : HEIGHTS) {
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    var at = origin.offset(dx, dy, dz);
                    var position = Vec3.atBottomCenterOf(at);
                    var bounds = npc.getBoundingBox().move(position.subtract(npc.position()));
                    if (hidden && !behindCamera(bounds.inflate(0.25), camera, forward)) continue;
                    if (!world.hasChunkAt(at) || !world.getWorldBorder().isWithinBounds(bounds)) continue;
                    var floor = world.getBlockState(at.below());
                    if (unsafe(floor) || !floor.isFaceSturdy(world, at.below(), Direction.UP)
                        || unsafe(world.getBlockState(at)) || unsafe(world.getBlockState(at.above()))
                        || !world.noCollision(npc, bounds)
                        || !world.getEntitiesOfClass(LivingEntity.class, bounds, LivingEntity::isAlive).isEmpty()) continue;
                    return position;
                }
            }
        }
        return null;
    }

    private static boolean behindCamera(AABB bounds, Vec3 camera, Vec3 forward) {
        // The most forward corner must still be behind the camera plane at any FOV.
        double x = forward.x >= 0 ? bounds.maxX : bounds.minX;
        double y = forward.y >= 0 ? bounds.maxY : bounds.minY;
        double z = forward.z >= 0 ? bounds.maxZ : bounds.minZ;
        return (x-camera.x)*forward.x + (y-camera.y)*forward.y + (z-camera.z)*forward.z < 0;
    }
}
