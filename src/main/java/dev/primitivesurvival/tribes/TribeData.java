package dev.primitivesurvival.tribes;

import com.google.gson.*;
import java.util.*;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/** One reloadable server catalog. Cultures never imply shared political relations. */
public final class TribeData {
    public static final List<String> CULTURES=List.of("woodland","river","steppe","arid","neanderthal","pale");
    public record Offer(String id,String item,int count,int price){}
    public record Culture(String id,int color,int accent,String timber,String wall,String roof,List<Offer> offers){}
    public record Stats(double health,double speed,double damage,double resistance){}
    public record Rules(Map<String,Culture> cultures,Stats human,Stats neanderthal,int scan,int path,int sleep,double detect,double chase,int spacing,double detection,double combatChase){}
    private static Rules read(JsonObject j){
        var cultures=new LinkedHashMap<String,Culture>();
        for(String id:CULTURES){
            var c=j.getAsJsonObject("cultures").getAsJsonObject(id);var offers=new ArrayList<Offer>();var ids=new HashSet<String>();
            for(var e:c.getAsJsonArray("offers")){
                var o=e.getAsJsonObject();var v=new Offer(o.get("id").getAsString(),o.get("item").getAsString(),o.get("count").getAsInt(),o.get("price").getAsInt());
                if(!ids.add(v.id)||v.count<1||v.count>64||v.price<1||v.price>64||!BuiltInRegistries.ITEM.containsKey(Identifier.parse(v.item)))throw new IllegalArgumentException("Invalid offer "+v);offers.add(v);
            }
            if(offers.size()>5||id.equals("neanderthal")&&!offers.isEmpty())throw new IllegalArgumentException("Invalid trade roster");
            String timber=c.get("timber").getAsString(),wall=c.get("wall").getAsString(),roof=c.get("roof").getAsString();
            for(String b:List.of(timber,wall,roof))if(!BuiltInRegistries.BLOCK.containsKey(Identifier.parse(b)))throw new IllegalArgumentException("Unknown camp material "+b);
            cultures.put(id,new Culture(id,Integer.parseInt(c.get("color").getAsString(),16),Integer.parseInt(c.get("accent").getAsString(),16),timber,wall,roof,List.copyOf(offers)));
        }
        var r=j.getAsJsonObject("rules");var v=new Rules(Map.copyOf(cultures),stats(j.getAsJsonObject("human")),stats(j.getAsJsonObject("neanderthal")),r.get("scan_ticks").getAsInt(),r.get("path_ticks").getAsInt(),r.get("sleep_distance").getAsInt(),r.get("detect_distance").getAsDouble(),r.get("chase_distance").getAsDouble(),r.get("camp_spacing_chunks").getAsInt(),r.get("counterfeit_detection").getAsDouble(),r.has("combat_chase_distance")?r.get("combat_chase_distance").getAsDouble():r.get("chase_distance").getAsDouble());
        if(v.scan<10||v.path<10||v.sleep<32||v.sleep>128||v.detect<4||v.chase<v.detect||v.chase>96||v.spacing<16||v.spacing>128||!Double.isFinite(v.detection)||v.detection<0||v.detection>1||!Double.isFinite(v.combatChase)||v.combatChase<v.detect||v.combatChase>96)throw new IllegalArgumentException("Invalid tribal rules");return v;
    }
    private static Stats stats(JsonObject j){var s=new Stats(j.get("health").getAsDouble(),j.get("speed").getAsDouble(),j.get("damage").getAsDouble(),j.get("resistance").getAsDouble());if(s.health<1||s.health>100||s.speed<=0||s.speed>1||s.damage<0||s.damage>20||s.resistance<0||s.resistance>1)throw new IllegalArgumentException("Invalid tribe stats");return s;}
    private static volatile Rules rules;
    public static Rules get(){if(rules==null){try(var stream=TribeData.class.getResourceAsStream("/data/primitive_survival/tribal_beta1/default.json");var reader=new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)){rules=read(JsonParser.parseReader(reader).getAsJsonObject());}catch(Exception e){throw new IllegalStateException(e);}}return rules;}
    public static Culture culture(String id){return get().cultures.getOrDefault(id,get().cultures.get("woodland"));}
    public static void initialize(){ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:tribal_beta1"),new SimpleReloadListener<Rules>(){
        @Override protected Rules prepare(PreparableReloadListener.SharedState s){try(var r=s.resourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:tribal_beta1/default.json")).openAsReader()){return read(JsonParser.parseReader(r).getAsJsonObject());}catch(Exception e){throw new IllegalArgumentException("Invalid Beta1 tribal data",e);}}
        @Override protected void apply(Rules r,PreparableReloadListener.SharedState s){rules=r;}
    });}
}
