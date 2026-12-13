package dev.primitivesurvival;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The server records the actual head rock; the localized name survives saves and language changes. */
public final class StoneHammerItem extends Item {
    public StoneHammerItem(Properties properties){super(properties);}
    public static String material(ItemStack stack){
        var recorded=stack.get(ModComponents.STONE_MATERIAL);
        if(recorded!=null)return recorded;
        // Old hammers have no provenance. Only unique historical strengths can identify their rock.
        return switch(stack.getMaxDamage()){case 5->"stone";case 192->"granite";case 224->"quartzite";default->"unknown";};
    }
    @Override public Component getName(ItemStack stack){
        String rock=material(stack);
        var name=rock.equals("unknown")?Component.translatable("primitive.material.unknown"):
            Component.translatable("block."+(rock.equals("stone")?"minecraft":"primitive_survival")+"."+rock);
        return Component.translatable("item.primitive_survival.stone_hammer.material",super.getName(stack),name);
    }
}
