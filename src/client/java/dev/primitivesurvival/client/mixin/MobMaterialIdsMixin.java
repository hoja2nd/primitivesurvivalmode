package dev.primitivesurvival.client.mixin;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="net.irisshaders.iris.shaderpack.IdMap",remap=false)
abstract class MobMaterialIdsMixin {
    /** Give unlisted mobs (including our tribes and wildlife) an ID without changing pack-defined effects. */
    @ModifyVariable(method="parseEntityIdMap",at=@At("HEAD"),argsOnly=true,require=0)
    private static Properties primitive$mobIds(Properties input) {
        boolean bliss=input.getProperty("entity.1802","").contains("piglin_brute");
        boolean complementary=input.getProperty("entity.50104","").contains("piglin_brute");
        if(!bliss && !complementary) return input;
        String key=bliss ? "entity.1830" : "entity.50252";
        if(input.containsKey(key)) return input;
        var assigned=new HashSet<String>();
        for(var value:input.values()) for(var entry:value.toString().split("\\s+"))
            assigned.add(entry.contains(":") ? entry : "minecraft:"+entry);
        var missing=new StringJoiner(" ");
        for(var type:BuiltInRegistries.ENTITY_TYPE) {
            if(type==EntityTypes.PLAYER || type==EntityTypes.ARMOR_STAND || type==EntityTypes.MANNEQUIN
                || !DefaultAttributes.hasSupplier(type)) continue;
            String id=BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            if(!assigned.contains(id)) missing.add(id);
        }
        var result=new Properties();
        result.putAll(input);
        result.setProperty(key,missing.toString());
        return result;
    }
}
