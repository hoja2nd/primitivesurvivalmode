package dev.primitivesurvival.entities;
import com.google.gson.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public final class AnimalAIConfigTest {
    private JsonObject data(){return JsonParser.parseString("""
        {"roles":["territorial","predator"],"players":"territorial","flee":40,"safe":60,"warn":25,"attack":20,"hunt":40,"scan_ticks":20,"unseen_ticks":100,"rest_ticks":1200,"flee_speed":1.6,"chase_speed":1.2,"prey":["minecraft:sheep"]}
        """).getAsJsonObject();}
    @Test void composedRolesAndIndependentPolicy(){var p=AnimalAIConfig.parse(data());assertTrue(p.has("territorial")&&p.has("predator"));assertEquals(40,p.search());assertEquals(60,p.safe());assertEquals("territorial",p.players());assertTrue(p.prey().contains("minecraft:sheep"));}
    @Test void rejectNoHysteresis(){var v=data();v.addProperty("safe",40);assertThrows(IllegalArgumentException.class,()->AnimalAIConfig.parse(v));}
    @Test void rejectInvertedWarningAttack(){var v=data();v.addProperty("attack",30);assertThrows(IllegalArgumentException.class,()->AnimalAIConfig.parse(v));}
    @Test void rejectPerTickEntityScans(){var v=data();v.addProperty("scan_ticks",1);assertThrows(IllegalArgumentException.class,()->AnimalAIConfig.parse(v));}
    @Test void peacefulAggressionCanBeDisabledWithoutChangingRolesOrDistances(){var v=data();assertTrue(AnimalAIConfig.parse(v).attacksInPeaceful());v.addProperty("attacks_in_peaceful",false);var p=AnimalAIConfig.parse(v);assertFalse(p.attacksInPeaceful());assertTrue(p.has("territorial"));assertEquals(20,p.attack());}
    @Test void rejectUnknownRoleAndAggression(){var v=data();v.add("roles",JsonParser.parseString("[\"wizard\"]"));assertThrows(IllegalArgumentException.class,()->AnimalAIConfig.parse(v));var invalid=data();invalid.addProperty("players","anything");assertThrows(IllegalArgumentException.class,()->AnimalAIConfig.parse(invalid));}
    @Test void optionalStepHeightPreservesNativeAndRejectsUnboundedClimbs(){var v=data();assertEquals(0,AnimalAIConfig.parse(v).stepHeight());v.addProperty("step_height",1);assertEquals(1,AnimalAIConfig.parse(v).stepHeight());v.addProperty("step_height",2);assertThrows(IllegalArgumentException.class,()->AnimalAIConfig.parse(v));}
}
