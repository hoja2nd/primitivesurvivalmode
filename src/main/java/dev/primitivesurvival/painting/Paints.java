package dev.primitivesurvival.painting;

import dev.primitivesurvival.ModComponents;
import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;

public final class Paints {
    public record Pigment(String item,int rgb){}
    public static final List<Pigment> PIGMENTS=List.of(
        new Pigment("primitive_survival:hematite_powder",0x994936),new Pigment("primitive_survival:fine_sandstone",0xb88a43),
        new Pigment("minecraft:lapis_lazuli",0x244ab3),new Pigment("primitive_survival:sulfur",0xe7c533),
        new Pigment("primitive_survival:cinnabar",0xe44627),new Pigment("minecraft:charcoal",0x24211e),
        new Pigment("minecraft:ink_sac",0x17232c),new Pigment("primitive_survival:limestone",0xe7e2ce),
        new Pigment("primitive_survival:verdigris",0x309a88),new Pigment("minecraft:cactus_flower",0xa32370));
    private static Item add(String name,Item.Properties properties){var id=Identifier.parse("primitive_survival:"+name);return Registry.register(BuiltInRegistries.ITEM,id,new Item(properties.setId(ResourceKey.create(Registries.ITEM,id))));}
    public static final Item SULFUR=add("sulfur",new Item.Properties());
    public static final Item VERDIGRIS=add("verdigris",new Item.Properties());
    public static final Item PAINT=Registry.register(BuiltInRegistries.ITEM,PaintBoxes.id("paint"),new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,PaintBoxes.id("paint"))).stacksTo(1)){
        @Override public void appendHoverText(ItemStack s,TooltipContext c,TooltipDisplay d,java.util.function.Consumer<net.minecraft.network.chat.Component> out,TooltipFlag flag){var colour=colour(s);if(colour!=null){out.accept(net.minecraft.network.chat.Component.literal(String.format("#%06X",colour.rgb())).withStyle(net.minecraft.ChatFormatting.GRAY));out.accept(net.minecraft.network.chat.Component.translatable("primitive.paint.remaining",colour.remaining()).withStyle(net.minecraft.ChatFormatting.GRAY));}}
    });
    public static Pigment pigment(ItemStack s){if(s.isEmpty())return null;String id=BuiltInRegistries.ITEM.getKey(s.getItem()).toString();return PIGMENTS.stream().filter(p->p.item.equals(id)).findFirst().orElse(null);}
    public static PaintColour colour(ItemStack s){return s.is(PAINT)?s.get(ModComponents.PAINT):null;}
    public static void set(ItemStack s,PaintColour colour){s.set(ModComponents.PAINT,colour);s.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(),List.of(),List.of(),List.of(colour.rgb())));}
    public static ItemStack stack(PaintColour colour){var s=new ItemStack(PAINT);set(s,colour);return s;}
    public static List<ItemStack> basic(){return PIGMENTS.stream().map(p->stack(PaintColour.base(p.rgb))).toList();}
    public static void initialize(){}
    private Paints(){}
}
