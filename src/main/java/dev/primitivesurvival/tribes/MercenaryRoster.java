package dev.primitivesurvival.tribes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** World-wide ownership, including unloaded entities and players who are offline. */
public final class MercenaryRoster extends SavedData {
    record Location(Identifier dimension, ChunkPos chunk) {
        static final Codec<Location> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Identifier.CODEC.fieldOf("dimension").forGetter(Location::dimension),
            ChunkPos.CODEC.fieldOf("chunk").forGetter(Location::chunk)
        ).apply(fields, Location::new));
    }

    private record Member(UUID owner, Optional<Location> location) {
        private static final Codec<Member> STRUCTURED = RecordCodecBuilder.create(fields -> fields.group(
            UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(Member::owner),
            Location.CODEC.optionalFieldOf("location").forGetter(Member::location)
        ).apply(fields, Member::new));
        private static final Codec<Member> CODEC = Codec.withAlternative(STRUCTURED, UUIDUtil.STRING_CODEC,
            owner -> new Member(owner, Optional.empty()));
    }

    public static final Codec<MercenaryRoster> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Member.CODEC)
        .xmap(MercenaryRoster::new, roster -> roster.members);
    public static final SavedDataType<MercenaryRoster> TYPE = new SavedDataType<>(
        Identifier.parse("primitive_survival:mercenaries"), MercenaryRoster::new, CODEC, null);

    private final Map<UUID, Member> members;
    private final Map<UUID, Set<UUID>> byOwner = new HashMap<>();

    public MercenaryRoster() {
        this(Map.of());
    }

    private MercenaryRoster(Map<UUID, Member> saved) {
        members = new HashMap<>(saved);
        members.forEach((npc, member) -> index(npc, member.owner()));
    }

    public static MercenaryRoster get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private void index(UUID npc, UUID owner) {
        byOwner.computeIfAbsent(owner, key -> new HashSet<>()).add(npc);
    }

    public int count(UUID owner) {
        return mercenaries(owner).size();
    }

    Set<UUID> mercenaries(UUID owner) {
        return byOwner.getOrDefault(owner, Set.of());
    }

    Location location(UUID npc) {
        var member = members.get(npc);
        return member == null ? null : member.location().orElse(null);
    }

    // UUIDs are unique within a level, but damaged saves can contain copies in separate levels.
    static boolean ambiguous(TribeNpc npc) {
        for (var world : ((ServerLevel)npc.level()).getServer().getAllLevels()) {
            var entity = world.getEntity(npc.getUUID());
            if (entity != null && entity != npc && !entity.isRemoved()) return true;
        }
        return false;
    }

    boolean active(UUID npc, UUID owner) {
        var ids = mercenaries(owner);
        // Preserve even an overfull saved roster. A stable order keeps the same three active after reload.
        return ids.contains(npc) && (ids.size() <= 3 || ids.stream().sorted().limit(3).anyMatch(npc::equals));
    }

    public boolean claim(UUID npc, UUID owner) {
        var current = members.get(npc);
        if (current != null) return current.owner().equals(owner) && active(npc, owner);
        if (count(owner) >= 3) return false;
        members.put(npc, new Member(owner, Optional.empty()));
        index(npc, owner);
        setDirty();
        return true;
    }

    void remember(TribeNpc npc, ServerLevel level) {
        var current = members.get(npc.getUUID());
        if (current == null || !current.owner().equals(npc.employer())) return;
        var chunk = npc.chunkPosition();
        var dimension = level.dimension().identifier();
        var previous = current.location().orElse(null);
        if (previous != null && previous.dimension().equals(dimension) && previous.chunk().equals(chunk)) return;
        if (ambiguous(npc)) return;
        members.put(npc.getUUID(), new Member(current.owner(), Optional.of(new Location(dimension, chunk))));
        setDirty();
    }

    void release(TribeNpc npc) {
        if (npc.hired() && !ambiguous(npc)) release(npc.getUUID(), npc.employer());
    }

    void release(UUID npc, UUID expectedOwner) {
        var member = members.get(npc);
        if (member == null || !member.owner().equals(expectedOwner)) return;
        members.remove(npc);
        var hired = byOwner.get(member.owner());
        hired.remove(npc);
        if (hired.isEmpty()) byOwner.remove(member.owner());
        setDirty();
    }
}
