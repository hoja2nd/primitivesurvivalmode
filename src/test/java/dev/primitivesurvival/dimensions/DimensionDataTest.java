package dev.primitivesurvival.dimensions;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DimensionDataTest {
    private static final Path DATA=Path.of("src/main/resources/data");
    private static JsonObject read(String path) throws Exception {
        return JsonParser.parseString(Files.readString(DATA.resolve(path+".json"))).getAsJsonObject();
    }
    @Test void bottlesOnlyAnimateInHands() throws Exception {
        for(String id:List.of("nether_flask","fire_bottle")) {
            var model=read("../assets/primitive_survival/items/lit_"+id).getAsJsonObject("model");
            assertEquals("minecraft:display_context",model.get("property").getAsString());
            assertEquals("primitive_survival:item/lit_"+id,model.getAsJsonObject("fallback").get("model").getAsString());
            var contexts=new HashSet<String>();
            for(var entry:model.getAsJsonArray("cases")) {
                var parts=entry.getAsJsonObject().getAsJsonObject("model").getAsJsonArray("models");
                var flame=parts.get(1).getAsJsonObject().getAsJsonObject("model");
                var body="primitive_survival:item/"+(flame.get("first_person").getAsBoolean()?"held_":"")+id;
                assertEquals(body,parts.get(0).getAsJsonObject().get("model").getAsString());
                assertEquals(body,parts.get(1).getAsJsonObject().get("base").getAsString());
                assertEquals("primitive_survival:bottle_flame",flame.get("type").getAsString());
                assertEquals(id.equals("nether_flask"),flame.get("soul").getAsBoolean());
                for (var when:entry.getAsJsonObject().getAsJsonArray("when")) {
                    contexts.add(when.getAsString());
                    assertEquals(when.getAsString().startsWith("first"),flame.get("first_person").getAsBoolean());
                }
            }
            assertEquals(Set.of("firstperson_righthand","firstperson_lefthand","thirdperson_righthand","thirdperson_lefthand"),contexts);
        }
    }
    @Test void onlyTheAttachedFaceRendersOnWalls() throws Exception {
        var parts=read("../assets/primitive_survival/blockstates/portal_flame").getAsJsonArray("multipart");
        var walls=List.of("north","east","south","west");
        for (String face:walls) {
            var matches=parts.asList().stream().map(JsonElement::getAsJsonObject)
                .filter(part->Arrays.asList(part.getAsJsonObject("when").get("facing").getAsString().split("[|]")).contains(face))
                .map(part->part.getAsJsonObject("apply")).toList();
            assertEquals(1,matches.size());
            assertEquals("minecraft:block/soul_fire_side0",matches.getFirst().get("model").getAsString());
            assertEquals(90*walls.indexOf(face),matches.getFirst().get("y").getAsInt());
        }
    }
    @Test void finitePositiveStockAndMetalWhitelist() throws Exception {
        var market=read("primitive_survival/settlements/piglins");
        var stock=market.getAsJsonObject("goods");
        assertEquals(Set.of("primitive_survival:obsidian","minecraft:fire_charge","minecraft:leather",
            "minecraft:soul_sand","minecraft:nether_brick","minecraft:gravel","minecraft:blackstone",
            "minecraft:quartz","minecraft:ancient_debris","minecraft:netherite_scrap","minecraft:porkchop",
            "minecraft:crimson_fungus","minecraft:warped_fungus","minecraft:glowstone_dust","minecraft:magma_cream",
            "minecraft:blaze_rod","minecraft:ghast_tear","minecraft:nether_wart"),stock.keySet());
        var payments=market.getAsJsonObject("payments");
        for (var k:List.of("minecraft:gold_ingot","minecraft:netherite_ingot","minecraft:diamond",
                "minecraft:emerald","minecraft:amethyst_shard","primitive_survival:rough_opal"))
            assertTrue(payments.get(k).getAsDouble()>0);
        for (var k:List.of("minecraft:iron_nugget","minecraft:copper_ingot","primitive_survival:mercury_bottle",
                "primitive_survival:tin_nugget","primitive_survival:bronze_ingot","primitive_survival:meteoric_iron_ingot"))
            assertFalse(payments.has(k));
        assertTrue(stock.entrySet().stream().allMatch(e->e.getValue().getAsDouble()>0));
        assertTrue(Collections.disjoint(payments.keySet(),stock.keySet()));
        assertTrue(market.get("max_types").getAsInt()<stock.size());
    }
    @Test void periodLootAndFortressPopulation() throws Exception {
        var fortress=read("minecraft/worldgen/structure/fortress");
        var spawns=fortress.getAsJsonObject("spawn_overrides").getAsJsonObject("monster").getAsJsonArray("spawns");
        assertEquals(List.of("minecraft:blaze","minecraft:piglin","minecraft:magma_cube"),
            spawns.asList().stream().map(e->e.getAsJsonObject().get("type").getAsString()).toList());
        var blaze=spawns.get(0).getAsJsonObject();
        assertEquals(10,blaze.get("weight").getAsInt());
        assertEquals(28,spawns.asList().stream().mapToInt(s->s.getAsJsonObject().get("weight").getAsInt()).sum());
        assertEquals(2,blaze.getAsJsonObject("count").get("min_inclusive").getAsInt());
        assertEquals(3,blaze.getAsJsonObject("count").get("max_inclusive").getAsInt());
        for (String name:List.of("nether_bridge","bastion_bridge","bastion_hoglin_stable","bastion_other",
                "bastion_treasure","end_city_treasure","stronghold_corridor","stronghold_crossing","stronghold_library")){
            var loot=read("minecraft/loot_table/chests/"+name).toString();
            for (var excluded:List.of("crying_obsidian","respawn_anchor","shulker","potion","dragon_head","dried_ghast","enchanted_book"))
                assertFalse(loot.contains(excluded),name+" "+excluded);
        }
        assertTrue(read("minecraft/loot_table/gameplay/piglin_bartering").getAsJsonArray("pools").isEmpty());
    }
    @Test void sulfurDiamondMercuryOnlyInCenterColumn() throws Exception {
        var row=read("primitive_survival/hand_recipes/nether_flask");
        assertFalse(row.get("shapeless").getAsBoolean());
        var layout=row.getAsJsonArray("layouts").get(0).getAsJsonArray();
        assertEquals(3,layout.size());
        var names=List.of("minecraft:potent_sulfur","minecraft:diamond","primitive_survival:mercury_bottle");
        for(int i=0;i<3;i++){
            var cell=layout.get(i).getAsJsonObject();
            assertEquals(1+3*i,cell.get("slot").getAsInt());
            assertEquals(1,cell.get("count").getAsInt());
            assertEquals(names.get(i),row.getAsJsonArray("materials").get(cell.get("ingredient").getAsInt())
                .getAsJsonObject().get("item").getAsString());
        }
    }
}
