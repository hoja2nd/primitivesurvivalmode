package dev.primitivesurvival.world;
import com.google.gson.*;
/** Startup balance shared by natural pine decoration and native random ticks. */
public final class ResinRules {
    private static final JsonObject DATA=read();
    private static JsonObject read(){try(var in=ResinRules.class.getResourceAsStream("/data/primitive_survival/resources/resin.json");var reader=new java.io.InputStreamReader(java.util.Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)){var data=JsonParser.parseReader(reader).getAsJsonObject();int chance=data.get("regrowth_one_in").getAsInt();double natural=data.get("natural_mature_chance").getAsDouble();if(chance<1||chance>4096||!Double.isFinite(natural)||natural<0||natural>1)throw new IllegalArgumentException("Invalid resin rules");return data;}catch(java.io.IOException e){throw new IllegalStateException(e);}}
    public static int regrowthOneIn(){return DATA.get("regrowth_one_in").getAsInt();}
    public static float naturalMatureChance(){return DATA.get("natural_mature_chance").getAsFloat();}
}
