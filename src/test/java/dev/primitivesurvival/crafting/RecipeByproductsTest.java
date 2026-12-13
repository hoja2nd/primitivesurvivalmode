package dev.primitivesurvival.crafting;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecipeByproductsTest {
    private final List<RecipeByproducts.Entry> gold = List.of(
        new RecipeByproducts.Entry("primitive_survival:placer_gold",1,.02),
        new RecipeByproducts.Entry("minecraft:gold_nugget",1,.005));
    @Test void rollsEachRewardIndependentlyPerCompletedCraft() {
        double[] values={.019,.005,.02,.0049,0,0};var index=new AtomicInteger();
        assertEquals(Map.of("primitive_survival:placer_gold",2,"minecraft:gold_nugget",2),
            RecipeByproducts.roll(gold,3,()->values[index.getAndIncrement()]));
        assertEquals(6,index.get());
    }
    @Test void failedCraftCannotRollOrGrantRewards() {
        assertTrue(RecipeByproducts.roll(gold,0,()->{throw new AssertionError("Unexpected RNG");}).isEmpty());
        assertThrows(IllegalArgumentException.class,()->RecipeByproducts.roll(gold,65,()->0));
    }
    @Test void dataSupportsFutureRewardsAndRejectsInvalidQuantitiesAndChances() {
        var row=JsonParser.parseString("{\"byproducts\":[{\"item\":\"minecraft:quartz\",\"count\":2,\"chance\":1}]}").getAsJsonObject();
        assertEquals(Map.of("minecraft:quartz",128),RecipeByproducts.roll(RecipeByproducts.read(row),64,()->.9));
        for(double chance:new double[]{-.01,1.01,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->new RecipeByproducts.Entry("minecraft:gold_nugget",1,chance));
        row.getAsJsonArray("byproducts").get(0).getAsJsonObject().addProperty("count",1.5);
        assertThrows(ArithmeticException.class,()->RecipeByproducts.read(row));
        assertTrue(RecipeByproducts.read(JsonParser.parseString("{}").getAsJsonObject()).isEmpty());
    }
}
