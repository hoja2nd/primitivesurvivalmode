package dev.primitivesurvival;

import static net.minecraft.commands.Commands.*;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.primitivesurvival.crafting.*;
import java.util.Map;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class DebugCommands {
    public static void initialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(literal("primitive")
            .executes(ctx -> info(ctx, "/primitive recipes | craft <id> [count] | test hunger [on|off] | test kit <axe|stone|metallurgy|combat> | test animal <type> | test carcass <type> | test armored_tribesman [metal] | test camp | test geology | test validate"))
            .then(literal("recipes").executes(ctx -> info(ctx, String.join(", ", RecipeCatalog.all().keySet()))))
            .then(literal("craft").then(argument("recipe", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(RecipeCatalog.all().keySet(), builder))
                .executes(ctx -> craft(ctx, 1)).then(argument("count", IntegerArgumentType.integer(1, 64)).executes(ctx -> craft(ctx, IntegerArgumentType.getInteger(ctx, "count"))))))
            .then(literal("test").requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(literal("hunger").executes(ctx -> hunger(ctx, null))
                    .then(literal("on").executes(ctx -> hunger(ctx, true)))
                    .then(literal("off").executes(ctx -> hunger(ctx, false))))
                .then(literal("kit").then(argument("path", StringArgumentType.word()).suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"axe","stone","metallurgy","combat"}, builder)).executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    switch (StringArgumentType.getString(ctx, "path")) {
                        case "axe" -> { give(player, new ItemStack(Items.OAK_LOG, 4)); give(player, new ItemStack(ModItems.METAL_NAIL, 16)); give(player, new ItemStack(ModItems.STONE_AXE)); give(player, new ItemStack(ModItems.GRANITE_PEBBLE)); }
                        case "stone" -> { give(player, new ItemStack(ModItems.CHERT_PEBBLE, 4)); give(player, new ItemStack(ModItems.BRANCH, 8)); give(player, new ItemStack(ModItems.PLANT_FIBER, 24)); give(player, new ItemStack(ModItems.GRANITE_PEBBLE)); }
                        case "metallurgy" -> {give(player,new ItemStack(Items.CLAY_BALL,64));give(player,new ItemStack(Items.BRICK,32));give(player,new ItemStack(Items.CHARCOAL,32));give(player,new ItemStack(ModItems.IRON_SAND,16));give(player,new ItemStack(ModItems.HEMATITE,16));give(player,new ItemStack(ModItems.BELLOWS));give(player,new ItemStack(ModItems.GRANITE_PEBBLE,8));give(player,new ItemStack(ModItems.EMBER));for(int i=3;i<5;i++)give(player,new ItemStack(dev.primitivesurvival.metallurgy.Facilities.BLOCKS[i]));}
                        case "combat" -> {give(player,new ItemStack(ModItems.STONE_HAMMER));give(player,new ItemStack(ModItems.STONE_KNIFE));give(player,new ItemStack(ModItems.STONE_AXE));give(player,new ItemStack(Items.STONE_SPEAR));give(player,new ItemStack(ModItems.CHERT_FLAKE,16));give(player,new ItemStack(ModItems.GRANITE_PEBBLE,16));give(player,new ItemStack(dev.primitivesurvival.fire.Torches.ITEM));give(player,new ItemStack(Items.SHIELD));}
                        default -> { return info(ctx, "Unknown kit. Use axe, stone, metallurgy or combat."); }
                    }
                    return info(ctx, "Test kit added. Open inventory with E and select a recipe in the book to fill the 3x3 grid automatically.");
                })))
                .then(literal("animal").then(argument("type", StringArgumentType.word()).suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"cow","pig","rabbit","wolf","deer","boar","bear","aurochs","mouflon","tribe_guard","tribe_hunter","tribe_warrior"}, builder)).executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    EntityType<?> type = entity(StringArgumentType.getString(ctx, "type"));
                    if (type == null) return info(ctx, "Unknown test animal.");
                    type.spawn(player.level(), player.blockPosition().offset(2, 0, 2), EntitySpawnReason.COMMAND);
                    return 1;
                })))
                .then(literal("carcass").then(argument("type",StringArgumentType.word()).suggests((ctx,builder)->SharedSuggestionProvider.suggest(new String[]{"cow","pig","deer","boar","bear","aurochs","mouflon","wolf"},builder)).executes(ctx->{
                    var p=ctx.getSource().getPlayerOrException();var type=entity(StringArgumentType.getString(ctx,"type"));if(type==null)return info(ctx,"Unknown species.");var e=type.create(p.level(),EntitySpawnReason.COMMAND);
                    if(!(e instanceof net.minecraft.world.entity.animal.Animal a))return info(ctx,"Species must be an animal.");a.setPos(p.position().add(2,0,2));dev.primitivesurvival.carcass.Carcasses.create(p.level(),a);return 1;
                })))
                .then(literal("armored_tribesman").executes(ctx->armored(ctx,"iron"))
                    .then(argument("metal",StringArgumentType.word()).suggests((ctx,b)->SharedSuggestionProvider.suggest(new String[]{"iron","bronze","brass","gold","meteoric_iron"},b)).executes(ctx->armored(ctx,StringArgumentType.getString(ctx,"metal")))))
                .then(literal("camp").executes(ctx->{var p=ctx.getSource().getPlayerOrException();boolean placed=new dev.primitivesurvival.tribes.Tribes.CampFeature().place(p.level(),p.level().getChunkSource().getGenerator(),p.getRandom(),p.blockPosition().offset(16,0,0));return info(ctx,placed?"Camp placed in the adjacent chunk.":"A flat clear 9x9 site is required in the adjacent chunk.");}))
                .then(literal("geology").executes(ctx->{var p=ctx.getSource().getPlayerOrException();var ores=new java.util.TreeMap<String,Integer>();var rocks=new java.util.TreeMap<String,Integer>();var pos=new net.minecraft.core.BlockPos.MutableBlockPos();int x0=(p.blockPosition().getX()>>4)*16,z0=(p.blockPosition().getZ()>>4)*16;
                    for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++)for(int y=p.level().getMinY()+5;y<Math.min(128,p.level().getMaxY());y++){pos.set(x,y,z);var block=p.level().getBlockState(pos).getBlock();String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).toString();if(dev.primitivesurvival.world.Geology.ROCKS.containsValue(block))rocks.merge(id,1,Integer::sum);if(dev.primitivesurvival.world.Geology.ORES.containsValue(block))ores.merge(id,1,Integer::sum);}
                    return info(ctx,"Current chunk geology: "+rocks+"; mineral veins: "+ores);
                }))
                .then(literal("validate").executes(ctx -> {
                    for (var entry : RecipeCatalog.all().entrySet()) RecipeCatalog.resolve(entry.getKey(), entry.getValue(), true);
                    return info(ctx, "Validated " + RecipeCatalog.all().size() + " loaded recipes. Automated results: build/reports/tests/test/index.html");
                }))
            )));
    }
    private static int armored(CommandContext<CommandSourceStack> ctx,String metal) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if(!java.util.Set.of("iron","bronze","brass","gold","meteoric_iron").contains(metal))return info(ctx,"iron / bronze / brass / gold / meteoric_iron");
        var p=ctx.getSource().getPlayerOrException();var n=dev.primitivesurvival.tribes.Tribes.TYPES.get("tribesman").create(p.level(),EntitySpawnReason.COMMAND);if(n==null)return 0;
        n.setPos(p.position().add(2,0,2));n.camp(n.blockPosition());n.job("guard");n.prepareEquipment();
        String prefix=metal.equals("gold")?"minecraft:golden":metal.equals("iron")?"minecraft:iron":"primitive_survival:"+metal;
        for(var slot:new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,net.minecraft.world.entity.EquipmentSlot.CHEST})n.setItemSlot(slot,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(prefix+(slot==net.minecraft.world.entity.EquipmentSlot.HEAD?"_helmet":"_chestplate")))));
        n.archer(false);n.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND,ItemStack.EMPTY);n.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new ItemStack(metal.equals("meteoric_iron")?dev.primitivesurvival.metallurgy.MeteoricIron.ITEMS.get("meteoric_iron_knife"):ModItems.IRON_KNIFE));
        p.level().addFreshEntity(n);return info(ctx,"갑옷 부족민 소환: "+metal+" / 고용료 "+dev.primitivesurvival.tribes.Mercenaries.price(n).total()+"골드");
    }
    private static int hunger(CommandContext<CommandSourceStack> ctx, Boolean enabled) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = ctx.getSource().getPlayerOrException();
        if (!TestingRules.testProfile()) {
            ctx.getSource().sendFailure(Component.literal("테스트 실행기에서만 사용할 수 있습니다. 일반 월드의 배고픔은 기본 규칙을 따릅니다."));
            return 0;
        }
        if (enabled != null) TestingRules.setNaturalHunger(player, enabled);
        return info(ctx, TestingRules.naturalHunger(player)
            ? "배고픔 감소: 켜짐. 평화로움에서도 활동에 따라 감소합니다. 재접속하면 기본 고정으로 돌아갑니다."
            : "배고픔 감소: 꺼짐. 18/20으로 고정됩니다. /primitive test hunger on 으로 켤 수 있습니다.");
    }
    private static int craft(CommandContext<CommandSourceStack> ctx, int count) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = ctx.getSource().getPlayerOrException();
        String id = StringArgumentType.getString(ctx, "recipe");
        String status = HandCrafting.select(player, id);
        return info(ctx, status.isEmpty() ? HandCrafting.craft(player, id, count, Map.of()) : status);
    }
    private static EntityType<?> entity(String name){var custom=dev.primitivesurvival.entities.Wildlife.TYPES.get(name);if(custom!=null)return custom;var tribe=dev.primitivesurvival.tribes.Tribes.TYPES.get(name);if(tribe!=null)return tribe;return switch(name){case "cow"->EntityTypes.COW;case "pig"->EntityTypes.PIG;case "rabbit"->EntityTypes.RABBIT;case "wolf"->EntityTypes.WOLF;default->null;};}
    private static int info(CommandContext<CommandSourceStack> ctx, String text) { ctx.getSource().sendSuccess(() -> Component.literal(text), false); return 1; }
    private static void give(ServerPlayer player, ItemStack stack) { if (!player.getInventory().add(stack)) net.minecraft.world.level.block.Block.popResource(player.level(), player.blockPosition(), stack); }
}
