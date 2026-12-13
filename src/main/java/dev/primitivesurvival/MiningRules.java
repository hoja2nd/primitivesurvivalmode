package dev.primitivesurvival;

import com.google.gson.*;
import dev.primitivesurvival.crafting.ToolFunctions;
import dev.primitivesurvival.world.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.Tool;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Shared startup data: native item prototypes and client/server prediction use identical values. */
public final class MiningRules {
    private static final JsonObject DATA=read();
    private static final String[] HOSTS={"chert","shale","hornfels","obsidian","quartzite","granite","basalt","limestone","sandstone","stone"};
    private static JsonObject read(){try(var in=MiningRules.class.getResourceAsStream("/data/primitive_survival/mining/rules.json");var reader=new InputStreamReader(Objects.requireNonNull(in),StandardCharsets.UTF_8)){
        return JsonParser.parseReader(reader).getAsJsonObject();
    }catch(IOException e){throw new IllegalStateException("Missing mining balance",e);}}
    private static String id(BlockState state){return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();}
    private static boolean contains(String array,String id){for(var v:DATA.getAsJsonArray(array))if(v.getAsString().equals(id))return true;return false;}
    public static boolean hammer(ItemStack stack){return stack.has(net.minecraft.core.component.DataComponents.TOOL)&&ToolFunctions.of(stack).contains("hammer");}
    public static boolean pickaxe(ItemStack stack){return ToolFunctions.of(stack).contains("pickaxe");}
    public static boolean stoneBlocked(BlockState state){return contains("stone_hammer_blocked",id(state));}
    /** The ore's own fracture group wins over its host and native metal-tier tags. */
    public static boolean stoneAllowed(BlockState state){return contains("stone_hammer_rocks",id(state))||DATA.getAsJsonObject("stone_hammer_ores").has(id(state));}
    public static Float stoneSpeed(BlockState state){
        var ores=DATA.getAsJsonObject("stone_hammer_ores");String id=id(state);
        if(!ores.has(id))return null;
        return net.minecraft.world.item.ToolMaterial.STONE.speed()*DATA.getAsJsonObject("stone_hammer_speeds").get(ores.get(id).getAsString()).getAsFloat();
    }
    public static int ironDurability(){return DATA.getAsJsonObject("iron_hammer").get("durability").getAsInt();}
    public static float obsidianHardness(){return DATA.get("obsidian_hardness").getAsFloat();}
    public static ToolMaterial ironMaterial(){var iron=ToolMaterial.IRON;return new ToolMaterial(iron.incorrectBlocksForDrops(),ironDurability(),DATA.getAsJsonObject("iron_hammer").get("speed").getAsFloat(),iron.attackDamageBonus(),iron.enchantmentValue(),iron.repairItems());}
    public static void initialize() {
        var ironPickaxe = ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(Items.IRON_PICKAXE));
        int durability = DATA.getAsJsonObject("iron_pickaxe").get("durability").getAsInt();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ironPickaxe,
            (components, context, ignored) -> components.set(DataComponents.MAX_DAMAGE, durability));

        setShovelSpeed(Items.STONE_SHOVEL, 3.0F);
        float metalSpeed = 5.0F;
        setShovelSpeed(Items.IRON_SHOVEL, metalSpeed);
        setShovelSpeed(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("bronze_shovel"), metalSpeed);
    }
    private static void setShovelSpeed(Item shovel, float speed) {
        var key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.ITEM.getKey(shovel));
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(key, (components, context, ignored) -> {
            var tool = components.build().get(DataComponents.TOOL);
            var rules = tool.rules().stream().map(rule -> rule.speed().isPresent()
                ? new Tool.Rule(rule.blocks(), Optional.of(speed), rule.correctForDrops())
                : rule).toList();
            components.set(DataComponents.TOOL, new Tool(rules, tool.defaultMiningSpeed(),
                tool.damagePerBlock(), tool.canDestroyBlocksInCreative()));
        });
    }
    private static Item item(String id){return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));}
    public static List<ItemStack> drops(BlockState state,LootParams.Builder context,List<ItemStack> original){
        var instance=context.getOptionalParameter(LootContextParams.TOOL);
        ItemStack tool=instance instanceof ItemStack stack?stack:instance instanceof ItemStackTemplate template?template.create():ItemStack.EMPTY;
        if(!tool.isEmpty()&&contains("hammer_no_drop",id(state))){
            if(hammer(tool))return List.of();
            if(pickaxe(tool))return tool.isCorrectToolForDrops(state)?List.of(new ItemStack(state.getBlock())):List.of();
        }
        if(tool.isEmpty()||original.isEmpty()||!(hammer(tool)||pickaxe(tool)))return original;
        var rocks=DATA.getAsJsonObject("rocks");var ores=DATA.getAsJsonObject("ores");String id=id(state);
        if(!rocks.has(id)&&!ores.has(id))return original;
        if(!tool.isCorrectToolForDrops(state)||tool.is(ModItems.STONE_HAMMER)&&stoneBlocked(state))return List.of();
        if(rocks.has(id))return List.of(hammer(tool)?new ItemStack(item(rocks.get(id).getAsString())):new ItemStack(state.getBlock()));
        var definition=ores.getAsJsonObject(id);var drops=new ArrayList<ItemStack>();
        for(var stack:original){
            // Keep native copper yield/Fortune and all other mineral loot. Silk Touch must
            // still yield the requested gold/copper fragment rather than bypassing the process.
            if(definition.has("fragment"))drops.add(new ItemStack(item(definition.get("fragment").getAsString()),stack.getCount()));
            else drops.add(stack);
        }
        if(hammer(tool)&&(!definition.has("host_drop")||definition.get("host_drop").getAsBoolean())){
            String host=definition.get("host").getAsString();
            if(state.hasProperty(Geology.ORE_HOST))host=HOSTS[state.getValue(Geology.ORE_HOST)];
            else if(definition.has("regional")&&definition.get("regional").getAsBoolean()){
                var origin=context.getOptionalParameter(LootContextParams.ORIGIN);
                if(origin!=null){var w=context.getLevel();var at=BlockPos.containing(origin);int actual=Geology.column(w,w.getChunkSource().getGenerator(),at.getX(),at.getZ()).at(at.getY());
                    if(GeologyPlan.oreHost(id,actual))host=HOSTS[actual];}
            }
            drops.add(new ItemStack(item(DATA.getAsJsonObject("host_pebbles").get(host).getAsString())));
        }
        return drops;
    }
}
