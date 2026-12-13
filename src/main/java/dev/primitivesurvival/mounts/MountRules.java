package dev.primitivesurvival.mounts;

import com.google.gson.*;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

public final class MountRules {
    public record Values(int capture,double range,double velocity,int minimum,int maximum,int pathTicks,double buck,double horse,double donkey,double mule,int columns){}
    private static volatile Values values=new Values(200,20,1.2,400,800,12,2.4,1.18,1.2,1.12,6);
    public static Values get(){return values;}
    public static void initialize(){ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:mounts"),new SimpleReloadListener<Values>(){
        @Override protected Values prepare(PreparableReloadListener.SharedState state){
            try(var reader=state.resourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:mounts/default.json")).openAsReader()){
                var j=JsonParser.parseReader(reader).getAsJsonObject();var v=new Values(j.get("capture_ticks").getAsInt(),j.get("throw_range").getAsDouble(),j.get("throw_speed").getAsDouble(),j.get("tame_min_ticks").getAsInt(),j.get("tame_max_ticks").getAsInt(),j.get("path_ticks").getAsInt(),j.get("buck_speed").getAsDouble(),j.get("horse_speed_multiplier").getAsDouble(),j.get("donkey_speed_multiplier").getAsDouble(),j.get("mule_speed_multiplier").getAsDouble(),j.get("donkey_cargo_columns").getAsInt());
                if(v.capture<20||v.capture>2400||!Double.isFinite(v.range)||v.range<2||v.range>64||v.velocity<=0||v.velocity>3||v.minimum<20||v.maximum<v.minimum||v.maximum>2400||v.pathTicks<5||v.pathTicks>100||v.buck<.1||v.buck>3||v.horse<.1||v.horse>3||v.donkey<.1||v.donkey>3||v.mule<.1||v.mule>3||v.columns!=6)throw new IllegalArgumentException("Invalid mount values");return v;
            }catch(Exception e){throw new IllegalArgumentException("Invalid mount data",e);}
        }
        @Override protected void apply(Values v,PreparableReloadListener.SharedState state){values=v;}
    });}
}
