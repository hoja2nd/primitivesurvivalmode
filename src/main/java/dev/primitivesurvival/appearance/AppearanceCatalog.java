package dev.primitivesurvival.appearance;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Shared append-only preset IDs and explicitly authored four-tone material palettes. */
public final class AppearanceCatalog {
    public static final List<String> FIELDS=List.of("skin","eyes","hair","hairstyle","beard","body_hair","eye_shape");
    public static final int EDITABLE_FIELDS=5;
    private static final JsonObject DATA=load();
    private static final List<Integer> SKIN_ORDER=java.util.stream.IntStream.range(0,count(0)).boxed().sorted(Comparator.comparingInt(AppearanceCatalog::skinBrightness).reversed()).toList();
    private static int skinBrightness(int index){int base=palette(0,index)[2];return 2126*((base>>16)&255)+7152*((base>>8)&255)+722*(base&255);}
    public static int firstSkin(){return SKIN_ORDER.getFirst();}
    /** UI order only: persisted preset indices and every authored palette remain unchanged. */
    public static int cycle(int field,int index,int step){return field==0?SKIN_ORDER.get(Math.floorMod(SKIN_ORDER.indexOf(index)+step,SKIN_ORDER.size())):Math.floorMod(index+step,count(field));}
    private static JsonObject load(){
        try(var input=AppearanceCatalog.class.getResourceAsStream("/data/primitive_survival/appearance/presets.json")){
            if(input==null)throw new IOException("Missing appearance presets");
            var data=JsonParser.parseReader(new InputStreamReader(input,StandardCharsets.UTF_8)).getAsJsonObject();
            for(String field:FIELDS)if(data.getAsJsonArray(field).isEmpty()||data.getAsJsonArray(field).size()>32)throw new IOException("Invalid preset count: "+field);
            return data;
        }catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    public static int count(int field){return DATA.getAsJsonArray(FIELDS.get(field)).size();}
    public static String key(int field,int index){return "primitive.appearance.option."+FIELDS.get(field)+"."+DATA.getAsJsonArray(FIELDS.get(field)).get(index).getAsJsonObject().get("id").getAsString();}
    public static String id(int field,int index){return DATA.getAsJsonArray(FIELDS.get(field)).get(index).getAsJsonObject().get("id").getAsString();}
    public static int[] palette(int field,int index){return DATA.getAsJsonArray(FIELDS.get(field)).get(index).getAsJsonObject().getAsJsonArray("palette").asList().stream().mapToInt(c->0xff000000|Integer.parseInt(c.getAsString().substring(1),16)).toArray();}
    public static boolean valid(AppearanceProfile p){var v=p.values();for(int i=0;i<7;i++)if(v[i]<0||v[i]>=count(i))return false;return true;}
    public static AppearanceProfile random(Random random){var p=AppearanceProfile.DEFAULT;for(int i=0;i<EDITABLE_FIELDS;i++)p=p.with(i,random.nextInt(count(i)));return p;}
}
