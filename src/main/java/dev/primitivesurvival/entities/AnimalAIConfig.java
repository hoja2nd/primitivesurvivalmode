package dev.primitivesurvival.entities;

import com.google.gson.*;
import java.util.*;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

/** Independent of physical attributes and carcass yields; a species can have several roles. */
public final class AnimalAIConfig {
    public record Profile(Set<String> roles,String players,double flee,double safe,double warn,double attack,double hunt,
                          int scanTicks,int unseenTicks,int restTicks,double fleeSpeed,double chaseSpeed,Set<String> prey,boolean attacksInPeaceful,double stepHeight) {
        public boolean has(String role){return roles.contains(role);}
        public double search(){return Math.max(has("prey")?flee:0,Math.max(has("territorial")?warn:0,has("predator")?hunt:0));}
    }
    private static final Set<String> LARGE_PREY=Set.of("minecraft:rabbit","minecraft:sheep","minecraft:chicken","minecraft:pig","minecraft:cow","primitive_survival:deer","primitive_survival:mouflon");
    private static Profile p(Set<String> roles,String players,Set<String> prey){return p(roles,players,prey,0);}
    private static Profile p(Set<String> roles,String players,Set<String> prey,double stepHeight){return new Profile(roles,players,40,60,25,20,40,20,100,1200,1.6,1.2,prey,!roles.contains("prey"),stepHeight);}
    private static final Map<String,Profile> DEFAULTS=defaults();
    private static volatile Map<String,Profile> profiles=DEFAULTS;
    private static Map<String,Profile> defaults(){
        var m=new LinkedHashMap<String,Profile>();
        var prey=p(Set.of("prey"),"avoid",Set.of());
        for(String id:List.of("minecraft:rabbit","minecraft:sheep","minecraft:horse","minecraft:donkey","minecraft:mule","minecraft:cow","minecraft:mooshroom","minecraft:pig","minecraft:chicken","primitive_survival:deer","primitive_survival:mouflon"))m.put(id,prey);
        var rabbit=prey;
        m.put("minecraft:rabbit",new Profile(rabbit.roles(),rabbit.players(),40,60,25,20,40,20,100,1200,2.2,1.2,Set.of(),false,0));
        for(String id:List.of("minecraft:parrot","minecraft:bat","minecraft:sniffer"))m.put(id,prey);
        // A predator's diet and its response to humans are independent: shy small hunters flee humans.
        var smallHunter=p(Set.of("prey","predator"),"avoid",Set.of("minecraft:rabbit","minecraft:chicken"));
        for(String id:List.of("minecraft:fox","minecraft:ocelot","minecraft:cat"))m.put(id,smallHunter);
        // Approachable neutral animals retaliate when hurt; this does not grant unprovoked player attacks.
        for(String id:List.of("minecraft:goat","minecraft:llama","minecraft:trader_llama","minecraft:camel","minecraft:bee"))m.put(id,p(Set.of("territorial"),"retaliate",Set.of()));
        m.put("minecraft:camel",new Profile(Set.of("territorial"),"retaliate",40,60,25,20,40,20,100,1200,1.6,2.5,Set.of(),true,0));
        m.put("primitive_survival:boar",p(Set.of("territorial"),"territorial",Set.of()));
        m.put("primitive_survival:aurochs",p(Set.of("territorial"),"territorial",Set.of(),1));
        m.put("minecraft:wolf",p(Set.of("predator"),"hostile",LARGE_PREY));
        m.put("primitive_survival:bear",p(Set.of("territorial","predator"),"territorial",LARGE_PREY));
        m.put("primitive_survival:tiger",p(Set.of("territorial","predator"),"territorial",Set.of("primitive_survival:deer","primitive_survival:boar","minecraft:chicken")));
        m.put("minecraft:panda",p(Set.of("territorial"),"territorial",Set.of()));
        m.put("minecraft:polar_bear",p(Set.of("territorial","predator"),"territorial",Set.of("minecraft:salmon","minecraft:cod","minecraft:fox")));
        return Map.copyOf(m);
    }
    public static Profile get(String id){return profiles.get(id);}
    public static Map<String,Profile> all(){return profiles;}
    public static Profile parse(JsonObject v){
        var roles=strings(v,"roles");
        var p=new Profile(roles,v.get("players").getAsString(),v.get("flee").getAsDouble(),v.get("safe").getAsDouble(),v.get("warn").getAsDouble(),v.get("attack").getAsDouble(),v.get("hunt").getAsDouble(),v.get("scan_ticks").getAsInt(),v.get("unseen_ticks").getAsInt(),v.get("rest_ticks").getAsInt(),v.get("flee_speed").getAsDouble(),v.get("chase_speed").getAsDouble(),strings(v,"prey"),v.has("attacks_in_peaceful")?v.get("attacks_in_peaceful").getAsBoolean():!roles.contains("prey"),v.has("step_height")?v.get("step_height").getAsDouble():0);
        if(p.roles.isEmpty()||!Set.of("prey","territorial","predator").containsAll(p.roles)||!Set.of("avoid","retaliate","territorial","hostile").contains(p.players)
            ||!finite(p.flee,p.safe,p.warn,p.attack,p.hunt,p.fleeSpeed,p.chaseSpeed,p.stepHeight)||p.flee<1||p.hunt<1||p.warn<1||p.attack<0||p.attack>p.warn||p.safe<=Math.max(p.flee,Math.max(p.hunt,p.warn))||p.safe>96
            ||p.stepHeight<0||p.stepHeight>1.5
            ||p.scanTicks<10||p.scanTicks>200||p.unseenTicks<20||p.unseenTicks>1200||p.restTicks<20||p.restTicks>24000||p.fleeSpeed<.1||p.fleeSpeed>3||p.chaseSpeed<.1||p.chaseSpeed>3)throw new IllegalArgumentException("Invalid animal AI profile: "+v);
        for(String id:p.prey)Identifier.parse(id);
        return p;
    }
    private static boolean finite(double... values){for(double v:values)if(!Double.isFinite(v))return false;return true;}
    private static Set<String> strings(JsonObject v,String key){var result=new HashSet<String>();v.getAsJsonArray(key).forEach(e->result.add(e.getAsString()));return Set.copyOf(result);}
    public static void initialize(){
        try(var stream=AnimalAIConfig.class.getResourceAsStream("/data/primitive_survival/animal_ai/default.json");var reader=new java.io.InputStreamReader(java.util.Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)){
            double damage=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("minecraft:camel").get("attack_damage").getAsDouble();
            net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(net.minecraft.world.entity.EntityTypes.CAMEL,net.minecraft.world.entity.animal.camel.Camel.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,damage));
        }catch(java.io.IOException e){throw new IllegalStateException("Camel retaliation attributes",e);}
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:animal_ai"),new SimpleReloadListener<Map<String,Profile>>(){
            @Override protected Map<String,Profile> prepare(PreparableReloadListener.SharedState state){
                var loaded=new HashMap<>(DEFAULTS);
                state.resourceManager().listResources("animal_ai",id->id.getPath().endsWith(".json")).entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e->{
                    try(var reader=e.getValue().openAsReader()){
                        for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){Identifier.parse(entry.getKey());loaded.put(entry.getKey(),parse(entry.getValue().getAsJsonObject()));}
                    }catch(Exception ex){throw new IllegalArgumentException("Animal AI data "+e.getKey(),ex);}
                });return Map.copyOf(loaded);
            }
            @Override protected void apply(Map<String,Profile> values,PreparableReloadListener.SharedState state){profiles=values;}
        });
    }
}
