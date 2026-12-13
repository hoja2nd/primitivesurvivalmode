package dev.primitivesurvival.crafting;
import com.google.gson.JsonParser;
import java.nio.file.*;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
final class PanningLootTest {
    @Test void threeSandTablesHaveTheRequestedMineralsAndGoldRatios() throws Exception {
        var rules=PanningLoot.read(JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/primitive_survival/panning/loot.json"))).getAsJsonObject());
        assertEquals(.2,rules.ordinary().getFirst().chance());assertEquals(.3,rules.black().getFirst().chance());assertEquals(.05,rules.red().getFirst().chance());
        assertEquals("primitive_survival:hematite_powder",rules.red().getFirst().item());assertTrue(rules.red().stream().noneMatch(e->e.item().equals("primitive_survival:iron_sand")));
        for(int i=1;i<3;i++){assertEquals(rules.ordinary().get(i).chance()/2,rules.red().get(i).chance());assertEquals(rules.ordinary().get(i).chance()*2,rules.black().get(i).chance());}
        var a=new Random(2632026);var b=new Random(2632026);var c=new Random(2632026);int ordinary=0,red=0,black=0,redEmpty=0;
        for(int i=0;i<100000;i++){
            var normal=RecipeByproducts.roll(rules.ordinary(),1,a::nextDouble);var redRoll=RecipeByproducts.roll(rules.red(),1,b::nextDouble);var blackRoll=RecipeByproducts.roll(rules.black(),1,c::nextDouble);
            if(normal.containsKey("primitive_survival:iron_sand"))ordinary++;if(redRoll.containsKey("primitive_survival:hematite_powder"))red++;if(blackRoll.containsKey("primitive_survival:iron_sand"))black++;if(redRoll.isEmpty())redEmpty++;
            for(String id:new String[]{"primitive_survival:placer_gold","minecraft:gold_nugget"}){if(redRoll.containsKey(id))assertTrue(normal.containsKey(id));if(normal.containsKey(id))assertTrue(blackRoll.containsKey(id));}
        }
        assertTrue(ordinary>19500&&ordinary<20500);assertTrue(red>4600&&red<5400);assertTrue(black>29500&&black<30500);assertTrue(redEmpty>93000&&redEmpty<94500);
    }
    @Test void oldPacksKeepTheirTableAndInvalidRedSandOverridesAreRejected(){
        var old=JsonParser.parseString("{\"byproducts\":[{\"item\":\"primitive_survival:iron_sand\",\"count\":1,\"chance\":0.25}]}").getAsJsonObject();
        assertEquals(PanningLoot.read(old).ordinary(),PanningLoot.read(old).red());
        assertEquals(PanningLoot.read(old).ordinary(),PanningLoot.read(old).black());old.addProperty("red_sand_iron_chance",.5);assertEquals(.5,PanningLoot.read(old).red().getFirst().chance());
        old.addProperty("red_sand_iron_chance",1.01);assertThrows(IllegalArgumentException.class,()->PanningLoot.read(old));
        old.addProperty("red_sand_iron_chance",-.01);assertThrows(IllegalArgumentException.class,()->PanningLoot.read(old));
    }
    @Test void configuredOrdinaryIronChanceIsTwentyPercentAndRollsStayIndependent() throws Exception {
        var entries=RecipeByproducts.read(JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/primitive_survival/panning/loot.json"))).getAsJsonObject());
        assertEquals(.2,entries.stream().filter(e->e.item().equals("primitive_survival:iron_sand")).findFirst().orElseThrow().chance());assertEquals(3,RecipeByproducts.roll(entries,1,()->0).size());
        var random=new Random(2632026);int iron=0,empty=0;
        for(int i=0;i<100000;i++){var roll=RecipeByproducts.roll(entries,1,random::nextDouble);if(roll.containsKey("primitive_survival:iron_sand"))iron++;if(roll.isEmpty())empty++;}
        assertTrue(iron>19500&&iron<20500);assertTrue(empty>77000&&empty<79000);
    }
}
