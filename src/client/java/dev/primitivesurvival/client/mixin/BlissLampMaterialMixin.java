package dev.primitivesurvival.client.mixin;

import java.util.Properties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Iris uses the default block state to identify a BlockItem in the hand pass. */
@Pseudo
@Mixin(targets="net.irisshaders.iris.shaderpack.IdMap",remap=false)
abstract class BlissLampMaterialMixin {
    @ModifyVariable(method="parseBlockMap",at=@At("HEAD"),argsOnly=true,require=0)
    private static Properties primitive$stoneLamp(Properties properties){
        // Match the bundled Bliss material table only. Keep explicit pack mappings intact.
        if(!"minecraft:end_portal".equals(properties.getProperty("block.500","").trim())
                || !properties.getProperty("block.501","").contains("oak_sign")
                || !properties.getProperty("block.11","").contains("bamboo_sapling")
                || properties.containsKey("block.927")
                || properties.values().stream().anyMatch(v->v.toString().contains("primitive_survival:stone_lamp")))
            return properties;
        var mapped=(Properties)properties.clone();
        mapped.setProperty("block.927","primitive_survival:stone_lamp");
        return mapped;
    }
}
