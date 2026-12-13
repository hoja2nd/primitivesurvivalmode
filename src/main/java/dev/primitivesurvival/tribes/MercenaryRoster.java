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
        return members.get(npc).location().orElse(null);
    }

    public boolean claim(UUID npc, UUID owner) {
        var current = members.get(npc);
        if (current != null) return current.owner().equals(owner);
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
        members.put(npc.getUUID(), new Member(current.owner(), Optional.of(new Location(dimension, chunk))));
        setDirty();
    }

    public void release(UUID npc) {
        var member = members.remove(npc);
        if (member == null) return;
        var hired = byOwner.get(member.owner());
        hired.remove(npc);
        if (hired.isEmpty()) byOwner.remove(member.owner());
        setDirty();
    }
}
