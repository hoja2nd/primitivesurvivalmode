package dev.primitivesurvival;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

public final class ModComponents {
    public static final DataComponentType<dev.primitivesurvival.painting.PaintColour> PAINT=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:paint_colour"),DataComponentType.<dev.primitivesurvival.painting.PaintColour>builder().persistent(dev.primitivesurvival.painting.PaintColour.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(dev.primitivesurvival.painting.PaintColour.CODEC)).build());
    public static final DataComponentType<dev.primitivesurvival.food.BreadContents> BREAD=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:bread_contents"),DataComponentType.<dev.primitivesurvival.food.BreadContents>builder().persistent(dev.primitivesurvival.food.BreadContents.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(dev.primitivesurvival.food.BreadContents.CODEC)).build());
    public static final DataComponentType<dev.primitivesurvival.records.TabletState> TABLET_STATE=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:tablet_state"),DataComponentType.<dev.primitivesurvival.records.TabletState>builder().persistent(dev.primitivesurvival.records.TabletState.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(dev.primitivesurvival.records.TabletState.CODEC)).build());
    public static final DataComponentType<String> TABLET_LESSON=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:tablet_lesson"),DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    private static final Codec<java.util.List<String>> GEM_LIST = Codec.STRING.listOf(1, dev.primitivesurvival.equipment.BraceletGems.CAPACITY).xmap(java.util.List::copyOf, java.util.List::copyOf);
    public static final DataComponentType<java.util.List<String>> BRACELET_GEMS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:bracelet_gems"), DataComponentType.<java.util.List<String>>builder()
            .persistent(GEM_LIST).networkSynchronized(ByteBufCodecs.fromCodec(GEM_LIST)).build());
    public static final DataComponentType<String> HELMET_HORNS=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:helmet_horns"),DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    public static final DataComponentType<String> HELMET_HIDE=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:helmet_hide"),DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    public static final DataComponentType<Integer> FISHING_TACKLE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:fishing_tackle"), DataComponentType.<Integer>builder()
            .persistent(Codec.intRange(0, 3)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<dev.primitivesurvival.food.StewContents> STEW=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:stew_contents"),DataComponentType.<dev.primitivesurvival.food.StewContents>builder().persistent(dev.primitivesurvival.food.StewContents.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(dev.primitivesurvival.food.StewContents.CODEC)).build());
    public static final DataComponentType<Integer> SHARPENED_EDGE=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:sharpened_edge"),DataComponentType.<Integer>builder().persistent(Codec.intRange(0,1000000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Boolean> METEORIC_ETCHED=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:meteoric_etched"),DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DataComponentType<Integer> POLISH_WEAR=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:polish_wear"),DataComponentType.<Integer>builder().persistent(Codec.intRange(0,4095)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Long> LANTERN_FUEL=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:lantern_fuel"),DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final DataComponentType<Long> LANTERN_DEADLINE=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:lantern_deadline"),DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final DataComponentType<dev.primitivesurvival.brewing.PotBrew> POT_BREW=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:pot_brew"),DataComponentType.<dev.primitivesurvival.brewing.PotBrew>builder().ignoreSwapAnimation().persistent(dev.primitivesurvival.brewing.PotBrew.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(dev.primitivesurvival.brewing.PotBrew.CODEC)).build());
    public static final DataComponentType<dev.primitivesurvival.brewing.HerbalDose> HERBAL_DOSE=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:herbal_dose"),DataComponentType.<dev.primitivesurvival.brewing.HerbalDose>builder()
            .persistent(dev.primitivesurvival.brewing.HerbalDose.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(dev.primitivesurvival.brewing.HerbalDose.CODEC)).build());
    public static final DataComponentType<String> STONE_MATERIAL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:stone_material"),DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    public static final DataComponentType<String> JAVELIN_TOKEN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:javelin_token"),DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    public static final DataComponentType<Integer> JAVELIN_HALF_WEAR = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:javelin_half_wear"),DataComponentType.<Integer>builder().persistent(Codec.intRange(0,1)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Integer> STONE_WEAR = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:stone_wear"), DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 4096)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Long> EMBER_DEADLINE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:ember_deadline"), DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final DataComponentType<Long> TORCH_DEADLINE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:torch_deadline"), DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final DataComponentType<Long> BOTTLE_DEADLINE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:bottle_deadline"), DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    // Retired coating IDs are retained only so old saved items remain readable; they grant no effect.
    public static final DataComponentType<Boolean> RESIN_COATED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:resin_coated"),DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final DataComponentType<Integer> RESIN_WEAR = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Identifier.parse("primitive_survival:resin_wear"),DataComponentType.<Integer>builder().persistent(Codec.intRange(0,1)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DataComponentType<Long> TORCH_FUEL=Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,Identifier.parse("primitive_survival:torch_fuel"),DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static void initialize() {}
}
