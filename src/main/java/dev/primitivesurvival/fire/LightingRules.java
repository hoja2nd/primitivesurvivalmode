package dev.primitivesurvival.fire;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Shared client/server timing and brightness; recipes remain ordinary server data. */
public final class LightingRules {
    private static final JsonObject DATA=read();
    private static JsonObject read(){
        try(var stream=LightingRules.class.getResourceAsStream("/data/primitive_survival/lighting/rules.json");var reader=new java.io.InputStreamReader(Objects.requireNonNull(stream),StandardCharsets.UTF_8)){
            var data=JsonParser.parseReader(reader).getAsJsonObject();
            if(data.get("torch_lifetime_millis").getAsLong()<1000||data.get("lantern_lifetime_millis").getAsLong()!=2*data.get("torch_lifetime_millis").getAsLong())throw new IllegalArgumentException("Lantern lifetime must be twice the torch lifetime");
            for(String key:new String[]{"torch_light","lantern_light"})if(data.get(key).getAsInt()<1||data.get(key).getAsInt()>15)throw new IllegalArgumentException("Invalid light level");
            if(data.get("lantern_light").getAsInt()<=data.get("torch_light").getAsInt())throw new IllegalArgumentException("Lantern must be brighter");
            return data;
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    public static long torchLifetime(){return DATA.get("torch_lifetime_millis").getAsLong();}
    public static long lanternLifetime(){return DATA.get("lantern_lifetime_millis").getAsLong();}
    public static int torchLight(){return DATA.get("torch_light").getAsInt();}
    public static int lanternLight(){return DATA.get("lantern_light").getAsInt();}
}
