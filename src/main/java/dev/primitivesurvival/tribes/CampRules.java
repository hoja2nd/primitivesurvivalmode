package dev.primitivesurvival.tribes;

import com.google.gson.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Small server-side activity limits; no economic or unloaded-world simulation. */
public final class CampRules {
    public record Values(int scan,int activity,int feed,int huntRest,int raidMin,int raidMax,int raidDuration,int raidProtection,int raidDistance,int concurrentRaids,int combatants){}
    private static Values values;
    public static Values get(){if(values==null)try(var in=CampRules.class.getResourceAsStream("/data/primitive_survival/settlements/default.json");var r=new java.io.InputStreamReader(Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)){
        var j=JsonParser.parseReader(r).getAsJsonObject();values=new Values(j.get("scan_ticks").getAsInt(),j.get("activity_ticks").getAsInt(),j.get("feed_ticks").getAsInt(),j.get("hunt_rest_ticks").getAsInt(),j.get("raid_min_ticks").getAsInt(),j.get("raid_max_ticks").getAsInt(),j.get("raid_duration_ticks").getAsInt(),j.get("raid_protection_ticks").getAsInt(),j.get("raid_distance").getAsInt(),j.get("concurrent_raids").getAsInt(),j.get("combatants_per_camp").getAsInt());
        if(values.scan<20||values.activity<100||values.feed<200||values.raidMin<1200||values.raidMax<values.raidMin||values.raidDuration>2400||values.raidDistance>192||values.concurrentRaids>2||values.combatants>6)throw new IllegalArgumentException("Unsafe camp activity limits");
    }catch(java.io.IOException e){throw new IllegalStateException(e);}return values;}
    public static boolean food(net.minecraft.world.item.ItemStack item){return item.has(net.minecraft.core.component.DataComponents.FOOD);}
}
