package dev.primitivesurvival.tribes;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Direction;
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
            if (!owner.isAlive() || owner.isSpectator() || owner.isSleeping()) continue;
            var level = owner.level();
            for (var uuid : roster.mercenaries(owner.getUUID())) {
                var entity = level.getEntity(uuid);
                if (entity instanceof TribeNpc npc) {
                    recall(npc, owner, roster);
                    continue;
                }
                var location = roster.location(uuid);
                if (location != null && !location.dimension().equals(level.dimension().identifier())) continue;

                missing.add(uuid);
                var search = searches.get(uuid);
                if (search == null || search.level != level) {
                    // Old rosters only knew the UUID and owner. Check the original camp if the NPC is unloaded.
                    var source = location == null ? legacySource(level, uuid) : new Source(location.chunk(), 0);
                    searches.put(uuid, new Search(level, source, now));
                } else search.check(now);
            }
        }
        searches.keySet().retainAll(missing);
    }

    private static Source legacySource(ServerLevel level, UUID npc) {
        var camp = CampLedger.get(level).livingMemberCamp(level, npc);
        return camp == null ? null : new Source(ChunkPos.containing(camp.home()), 1);
    }

    private static void recall(TribeNpc npc, ServerPlayer owner, MercenaryRoster roster) {
        if (!npc.isAlive() || !owner.getUUID().equals(npc.employer())) return;
        if (npc.distanceToSqr(owner) > DISTANCE * DISTANCE) teleportNear(npc, owner);
        roster.remember(npc, owner.level());
    }

    private static void teleportNear(TribeNpc npc, ServerPlayer owner) {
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
        for (int radius = 2; radius <= 6; radius++) {
            for (int dy : HEIGHTS) {
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    var at = origin.offset(dx, dy, dz);
                    var position = Vec3.atBottomCenterOf(at);
                    var bounds = npc.getBoundingBox().move(position.subtract(npc.position()));
                    if (!behindCamera(bounds.inflate(0.25), camera, forward)
                        || !world.hasChunkAt(at) || !world.getWorldBorder().isWithinBounds(bounds)
                        || !world.getBlockState(at.below()).isFaceSturdy(world, at.below(), Direction.UP)
                        || !world.getFluidState(at).isEmpty() || !world.getFluidState(at.above()).isEmpty()
                        || !world.noCollision(npc, bounds)) continue;
                    npc.getNavigation().stop();
                    npc.getMoveControl().setWait();
                    npc.setDeltaMovement(Vec3.ZERO);
                    npc.resetFallDistance();
                    npc.teleportTo(position.x, position.y, position.z);
                    npc.setTarget(null);
                    return;
                }
            }
        }
    }

    private static boolean behindCamera(AABB bounds, Vec3 camera, Vec3 forward) {
        // The most forward corner must still be behind the camera plane at any FOV.
        double x = forward.x >= 0 ? bounds.maxX : bounds.minX;
        double y = forward.y >= 0 ? bounds.maxY : bounds.minY;
        double z = forward.z >= 0 ? bounds.maxZ : bounds.minZ;
        return (x-camera.x)*forward.x + (y-camera.y)*forward.y + (z-camera.z)*forward.z < 0;
    }
}
