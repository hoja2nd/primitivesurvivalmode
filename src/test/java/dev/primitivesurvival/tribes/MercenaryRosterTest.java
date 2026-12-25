package dev.primitivesurvival.tribes;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class MercenaryRosterTest {
    private static MercenaryRoster reload(MercenaryRoster source) {
        var data=MercenaryRoster.CODEC.encodeStart(JsonOps.INSTANCE,source).getOrThrow();
        return MercenaryRoster.CODEC.parse(JsonOps.INSTANCE,data).getOrThrow();
    }

    @Test void claimAndReleaseRequireTheSameOwner() {
        var roster=new MercenaryRoster();
        var owner=UUID.randomUUID();
        var other=UUID.randomUUID();
        var npc=UUID.randomUUID();
        assertTrue(roster.claim(npc,owner));
        assertTrue(roster.claim(npc,owner));
        assertFalse(roster.claim(npc,other));
        roster.release(npc,other);
        roster=reload(roster);
        assertTrue(roster.active(npc,owner));
        assertEquals(1,roster.count(owner));
        assertEquals(0,roster.count(other));
        roster.release(npc,owner);
        assertEquals(0,roster.count(owner));
        assertTrue(roster.claim(npc,other));
        roster.release(npc,owner);
        assertTrue(roster.active(npc,other));
    }

    @Test void overfullLegacySavePreservesRecordsAndLimitsActiveContracts() {
        var owner=UUID.randomUUID();
        var data=new JsonObject();
        for(int i=4;i>0;i--)data.addProperty(new UUID(0,i).toString(),owner.toString());
        var roster=MercenaryRoster.CODEC.parse(JsonOps.INSTANCE,data).getOrThrow();
        for(int i=0;i<2;i++){
            assertEquals(4,roster.count(owner));
            for(int j=1;j<=4;j++)assertEquals(j<=3,roster.claim(new UUID(0,j),owner));
            assertFalse(roster.claim(UUID.randomUUID(),owner));
            roster=reload(roster);
        }
        roster.release(new UUID(0,2),owner);
        assertTrue(roster.claim(new UUID(0,4),owner));
        assertEquals(3,roster.count(owner));
    }
}
