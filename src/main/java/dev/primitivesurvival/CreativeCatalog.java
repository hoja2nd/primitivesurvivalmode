package dev.primitivesurvival;

import com.google.gson.*;
import java.util.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.world.VanillaReplacements;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;

/** Ordered material/function groups plus native-ID items whose artwork belongs to this mod. */
public final class CreativeCatalog {
    private static JsonObject read(String path){try(var stream=CreativeCatalog.class.getResourceAsStream("/data/primitive_survival/"+path);var reader=new java.io.InputStreamReader(Objects.requireNonNull(stream),java.nio.charset.StandardCharsets.UTF_8)){return JsonParser.parseReader(reader).getAsJsonObject();}catch(java.io.IOException e){throw new IllegalStateException(e);}}
    public static List<ItemStack> entries(){
        var ordered=new LinkedHashSet<Item>();var resource=read("creative/order.json");
        for(var group:resource.getAsJsonObject("groups").entrySet())for(var entry:group.getValue().getAsJsonArray()){
            var id=Identifier.parse(entry.getAsString());if(!BuiltInRegistries.ITEM.containsKey(id))throw new IllegalArgumentException("Unknown creative item "+id);var item=BuiltInRegistries.ITEM.getValue(id);if(!VanillaReplacements.removed(item)&&dev.primitivesurvival.world.SurvivalWoods.visible(item))ordered.add(item);
        }
        // New unrelated items remain reachable while keeping every explicitly grouped item in place.
        BuiltInRegistries.ITEM.entrySet().stream().filter(e->e.getKey().identifier().getNamespace().equals(PrimitiveSurvival.MOD_ID)&&!VanillaReplacements.removed(e.getValue())&&dev.primitivesurvival.world.SurvivalWoods.visible(e.getValue())).sorted(Comparator.comparing(e->e.getKey().identifier().getPath())).forEach(e->ordered.add(e.getValue()));
        var config=read("brewing/herbalism.json");var result=new ArrayList<ItemStack>();
        ordered.remove(dev.primitivesurvival.tribes.CampStandard.BLOCK.asItem());
        for(var item:ordered){
            if(item==dev.primitivesurvival.painting.Paints.PAINT){result.addAll(dev.primitivesurvival.painting.Paints.basic());continue;}
            if(item==BrewingItems.RESTORATIVE)continue; // Parsing/effects remain for saved drinks; new medicines use one active item.
            var stack=new ItemStack(item);List<String> herbs=item==BrewingItems.STIMULANT?List.of("chili","ginseng"):item==BrewingItems.RESTORATIVE?List.of("ginseng","willow","reishi"):item==BrewingItems.ULTIMATE?BrewingData.ultimateHerbs(dev.primitivesurvival.difficulty.PrimitiveDifficulty.clientRealistic()):List.of();
            if(!herbs.isEmpty())stack.set(ModComponents.HERBAL_DOSE,BrewingData.dose(config,herbs));result.add(stack);
            if(item==BrewingItems.FILLED_POT)for(String stage:List.of("beer","mead","vinegar")){var pot=new ItemStack(item);PotBrews.set(pot,new PotBrew(stage,stage.equals("beer")?600:0,2400,-1,600,2400));result.add(pot);}
            if(dev.primitivesurvival.metallurgy.MeteoricFinish.gear(stack))result.add(dev.primitivesurvival.metallurgy.MeteoricFinish.finish(stack));
        }
        if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.clientRealistic())result.removeIf(dev.primitivesurvival.difficulty.EraContent::hidden);
        return List.copyOf(result);
    }
}
