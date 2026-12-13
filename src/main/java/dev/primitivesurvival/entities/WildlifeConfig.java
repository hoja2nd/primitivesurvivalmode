package dev.primitivesurvival.entities;
import com.google.gson.*;
import java.util.*;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
public final class WildlifeConfig {
    public record Profile(double health,double speed,double detect,double trigger,double chase,double damage,String nature,int meat,int hide,int bones,int antlers) {}
    private static final Map<String,Profile> DEFAULTS=Map.of(
        "deer",new Profile(20,.28,10,0,32,0,"shy",4,2,3,1),
        "boar",new Profile(32,.25,9,0,32,7,"retaliate",5,2,3,0),
        "wolf",new Profile(20,.3,16,16,40,6,"predator",4,2,3,0),
        "bear",new Profile(46,.30,12,3,40,11,"territorial",7,3,5,0),
        "wild_wolf",new Profile(20,.3,16,16,40,5,"predator",3,1,2,0),
        "aurochs",new Profile(58,.30,25,20,60,13,"territorial",12,6,8,0),
        "tiger",new Profile(40,.34,24,20,45,10,"territorial",12,3,7,0),
        "mouflon",new Profile(22,.28,40,0,60,0,"shy",4,2,3,0));
    private static volatile Map<String,Profile> profiles=DEFAULTS;
    public static Profile get(String species) {return profiles.getOrDefault(species,DEFAULTS.get("deer"));}
    public static String decide(Profile p,double distance,boolean attacked,boolean outsideHome) {
        if(outsideHome)return "return";
        if(distance>p.detect && !attacked)return "roam";
        return switch(p.nature) {case "shy"->"flee";case "retaliate"->attacked?"attack":"watch";case "territorial"->attacked||distance<=p.trigger?"attack":"warn";case "predator"->"attack";default->"roam";};
    }
    public static void initialize() {
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:wildlife"),new SimpleReloadListener<Map<String,Profile>>() {
            @Override protected Map<String,Profile> prepare(PreparableReloadListener.SharedState state) {
                var loaded=new HashMap<>(DEFAULTS);
                state.resourceManager().listResources("wildlife",id->id.getPath().endsWith(".json")).forEach((id,resource)->{
                    try(var reader=resource.openAsReader()) {
                        for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                            var v=entry.getValue().getAsJsonObject();
                            var p=new Profile(v.get("health").getAsDouble(),v.get("speed").getAsDouble(),v.get("detect").getAsDouble(),v.get("trigger").getAsDouble(),v.get("chase").getAsDouble(),v.get("damage").getAsDouble(),v.get("nature").getAsString(),v.get("meat").getAsInt(),v.get("hide").getAsInt(),v.get("bones").getAsInt(),v.get("antlers").getAsInt());
                            if(!DEFAULTS.containsKey(entry.getKey())||p.health<1||p.health>100||p.speed<=0||p.speed>1||p.detect<1||p.detect>48||p.chase<p.detect||p.chase>96||p.damage<0||p.damage>20||!Set.of("shy","retaliate","territorial","predator").contains(p.nature)||p.meat<0||p.meat>64||p.hide<0||p.hide>64||p.bones<0||p.bones>64||p.antlers<0||p.antlers>64)throw new IllegalArgumentException("Invalid animal profile "+entry.getKey());
                            loaded.put(entry.getKey(),p);
                        }
                    }catch(Exception e){throw new IllegalArgumentException("Wildlife data "+id,e);}
                });return Map.copyOf(loaded);
            }
            @Override protected void apply(Map<String,Profile> values,PreparableReloadListener.SharedState state){profiles=values;}
        });
    }
}
