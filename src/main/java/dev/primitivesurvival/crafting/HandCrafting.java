package dev.primitivesurvival.crafting;

import com.google.gson.*;
import java.util.*;
import java.util.stream.IntStream;
import dev.primitivesurvival.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.network.HandPayloads;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The server selects recipes, consumes grid materials and wears inventory tools. */
public final class HandCrafting {
    private static final CraftingEngine ENGINE = new CraftingEngine();
    private static final String STONE_HAMMER_RECIPE = "primitive_survival:stone_hammer";
    private static final int SLOT_COUNT=102; // Grid, inventory, cursor, pouch, actual offhand, retired empty compatibility cell.
    private static final Map<UUID, Integer> LAST_CRAFT = new HashMap<>();
    private static Set<Integer> range(int start, int end) { return IntStream.range(start, end).boxed().collect(java.util.stream.Collectors.toSet()); }
    private static Set<Integer> supplies() { var slots = range(9, SLOT_COUNT); slots.remove(45); return slots; }
    private static Set<Integer> sources() { var slots = range(0, SLOT_COUNT); slots.remove(45); return slots; }
    private static CraftingEngine.Scope scope(boolean quickMove) {
        return new CraftingEngine.Scope(range(0, 9), supplies(), quickMove ? range(9, 45) : Set.of(45));
    }
    public static void initialize() {
        RecipeKnowledge.initialize();
        PayloadTypeRegistry.serverboundPlay().register(HandPayloads.Request.TYPE, HandPayloads.Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HandPayloads.Sync.TYPE, HandPayloads.Sync.CODEC);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {LAST_CRAFT.remove(handler.player.getUUID());CraftingGridReturns.forget(handler.player);});
        ServerPlayNetworking.registerGlobalReceiver(HandPayloads.Request.TYPE, (payload, context) -> {
            var player = context.player();
            try {
                var request = JsonParser.parseString(payload.json()).getAsJsonObject();
                if(request.has("held_fire_water")){dev.primitivesurvival.fire.HeldFireWater.receive(player,request);return;}
                if (request.has("deposit_pouch")) {
                    if(request.has("menu") && request.get("menu").getAsInt() == player.containerMenu.containerId) MaterialPouch.depositCarried(player);
                    return;
                }
                if (request.has("open_pouch")) { MaterialPouch.open(player); return; }
                receive(player, request);
            } catch (RuntimeException e) {
                dev.primitivesurvival.PrimitiveSurvival.LOGGER.warn("Rejected crafting request: {}", e.getMessage());
            }
        });
    }
    public static void receive(ServerPlayer player, JsonObject request) {
        if (!RecipeBookPackets.validRequest(player, request)) return;
        RecipeBookNavigation.sync(player, request);
        switch (player.containerMenu) {
            case dev.primitivesurvival.metallurgy.FacilityMenu menu ->
                dev.primitivesurvival.metallurgy.FacilityCrafting.request(player, request);
            case dev.primitivesurvival.brewing.BrewingMenu menu ->
                dev.primitivesurvival.brewing.BrewingCrafting.request(player, request);
            case dev.primitivesurvival.furnace.PrimitiveFurnaceMenu menu ->
                dev.primitivesurvival.furnace.PrimitiveFurnaces.request(player, request);
            default -> {
                String status = "";
                if (request.has("select")) {
                    status = select(player, request.get("select").getAsString(),
                        request.has("variant") ? request.get("variant").getAsString() : "");
                    // A rotating card may select a different available variant than the suggested one.
                    if (status.isEmpty()) request.addProperty("variant", selected(player));
                }
                RecipePreview.select(player, request);
                if (request.has("craft")) {
                    int tick = player.tickCount;
                    if (tick - LAST_CRAFT.getOrDefault(player.getUUID(), tick - 4) < 4) return;
                    LAST_CRAFT.put(player.getUUID(), tick);
                    // Manual input can change the server preview before the next book sync.
                    refresh(player);
                    status = craft(player, request.has("recipe") ? request.get("recipe").getAsString() : selected(player),
                        request.get("count").getAsInt(), Map.of(),
                        request.has("quick_move") && request.get("quick_move").getAsBoolean());
                }
                sync(player, status);
                return;
            }
        }
        RecipePreview.select(player, request);
    }
    public static String selected(ServerPlayer player) { return ((SelectedRecipe)player.inventoryMenu).primitive$selected(); }
    public static String select(ServerPlayer player, String id) {
        return select(player,id,"");
    }
    private static String select(ServerPlayer player,String id,String preferred) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return "busy";
        RecipeKnowledge.discover(player);
        id=bookVariant(player,id,preferred);
        if (!RecipeCatalog.forLevel(player.level()).containsKey(id)) return "unknown_recipe";
        if (!RecipeCatalog.forLevel(player.level()).get(id).get("station").getAsString().equals("hand")) return "missing_station";
        if (!RecipeKnowledge.known(player).contains(id)||!RecipeKnowledge.bookVisible(player,id)) return "locked_recipe";
        var selection = (SelectedRecipe)player.inventoryMenu;
        boolean same = id.equals(selected(player))&&(player.inventoryMenu.getCraftSlots().isEmpty()||matching(player,id,RecipeCatalog.forLevel(player.level()).get(id))!=null);
        if(!same&&!CraftingGridReturns.returnGrid(player))return "return_space";
        int previousBatch = selection.primitive$batch();
        int batch = same ? Math.min(64, previousBatch + 1) : 1;
        if (same && previousBatch == 64 && !id.equals(STONE_HAMMER_RECIPE)) return "";
        selection.primitive$bookChoice(true);
        selection.primitive$select(id);
        var placement = autoFill(player, RecipeCatalog.resolve(id, RecipeCatalog.forLevel(player.level()).get(id), true), batch, same ? previousBatch : 0);
        String status = placement.status();
        // Intermediate input-slot notifications must not replace the explicit book choice.
        selection.primitive$select(id);
        selection.primitive$bookChoice(true);
        selection.primitive$batch(status.isEmpty() ? placement.batch() : same ? previousBatch : 0);
        if (same && previousBatch > 0 && !status.isEmpty()) status = "";
        refresh(player); player.inventoryMenu.broadcastChanges();
        return status;
    }
    private static String bookVariant(ServerPlayer player,String id,String preferred){
        String choice = RecipeCatalog.bookChoice(id,"",preferred,variant->{
            var row=RecipeCatalog.forLevel(player.level()).get(variant);
            return row!=null&&RecipeKnowledge.known(player).contains(variant)&&RecipeKnowledge.bookVisible(player,variant)&&RecipeConditions.check(player,row).isEmpty()
                &&canDiscover(player,RecipeCatalog.resolve(variant,row,true));
        });
        String visible = RecipeKnowledge.visibleVariant(player, id, choice);
        return visible.isEmpty() ? choice : visible;
    }
    public static boolean canDiscover(ServerPlayer player, CraftingEngine.Recipe recipe) {
        return canPrepare(player,recipe,null,Set.of(),Set.of());
    }
    /** Include already loaded station inputs without making preview/output stacks usable resources. */
    public static boolean canPrepare(ServerPlayer player,CraftingEngine.Recipe recipe,net.minecraft.world.Container loaded,Set<Integer> materialSlots,Set<Integer> toolSlots){
        var input = new ArrayList<>(snapshot(player, recipe));
        var materialSources=new HashSet<>(sources());var toolSources=new HashSet<>(supplies());
        var row=RecipeCatalog.forLevel(player.level()).get(recipe.id());
        if(row!=null)materialSources.removeIf(i->!validMaterial(player,row,stackAt(player,i)));
        if(loaded!=null)for(int i=0;i<loaded.getContainerSize();i++){
            var s=loaded.getItem(i);int index=input.size();
            input.add(new CraftingEngine.Stack(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),ToolWear.damage(s),ToolWear.maximum(s),s.getMaxStackSize(),ToolFunctions.of(s),ToolFunctions.fragile(s),true));
            if(materialSlots.contains(i)&&(row==null||validMaterial(player,row,s)))materialSources.add(index);if(toolSlots.contains(i))toolSources.add(index);
        }
        input.set(45, new CraftingEngine.Stack("minecraft:air", 0, 0, 0, 64, Set.of(), false, true));
        return ENGINE.craft(input, recipe, 1, Map.of(), Set.of(recipe.station()), new CraftingEngine.Scope(materialSources,toolSources,Set.of(45))).crafted() == 1;
    }
    private static boolean validMaterial(ServerPlayer player,JsonObject row,ItemStack stack) {
        return RecipeInputs.validMaterial(row,stack)&&RecipeLessons.allowsMaterial(player,row,stack);
    }
    static boolean insert(List<ItemStack> container, ItemStack moving) {
        for (var target : container) {
            if (target.isEmpty() || !ItemStack.isSameItemSameComponents(target, moving)) continue;
            int put = Math.min(target.getMaxStackSize() - target.getCount(), moving.getCount());
            target.grow(put); moving.shrink(put);
            if (moving.isEmpty()) return true;
        }
        for (int i = 0; i < container.size(); i++) if (container.get(i).isEmpty()) {
            int put = Math.min(moving.getMaxStackSize(), moving.getCount());
            container.set(i, moving.copyWithCount(put)); moving.shrink(put);
            if (moving.isEmpty()) return true;
        }
        return moving.isEmpty();
    }
    public static boolean toolsAvailable(ServerPlayer player,CraftingEngine.Recipe recipe,net.minecraft.world.Container loaded,Set<Integer> loadedTools){
        var input=new ArrayList<>(snapshot(player,recipe));var slots=new HashSet<>(supplies());
        if(loaded!=null)for(int i:loadedTools){var s=loaded.getItem(i);slots.add(input.size());input.add(new CraftingEngine.Stack(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),ToolWear.damage(s),ToolWear.maximum(s),s.getMaxStackSize(),ToolFunctions.of(s),ToolFunctions.fragile(s),true));}
        return ENGINE.hasTools(input,recipe,slots);
    }
    public static JsonArray missingTools(ServerPlayer player,CraftingEngine.Recipe recipe,net.minecraft.world.Container loaded,Set<Integer> loadedTools){
        var missing=new JsonArray();
        if(toolsAvailable(player,recipe,loaded,loadedTools))return missing;
        for(var option:recipe.alternatives()){
            var roles=new JsonArray();
            option.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry->{
                var single=new CraftingEngine.Recipe(recipe.id(),recipe.category(),recipe.materials(),List.of(Map.of(entry.getKey(),entry.getValue())),recipe.station(),recipe.result());
                if(!toolsAvailable(player,single,loaded,loadedTools))roles.add(entry.getKey());
            });
            missing.add(roles);
        }
        return missing;
    }
    private record BookPlacement(String status, int batch) {}

    private static BookPlacement autoFill(ServerPlayer player, CraftingEngine.Recipe recipe, int batch, int previousBatch) {
        var snapshot = snapshot(player, recipe);
        var materialSources = new HashSet<>(sources());
        var row = RecipeCatalog.forLevel(player.level()).get(recipe.id());
        materialSources.removeIf(i -> !validMaterial(player,row,stackAt(player,i)));
        if (!ENGINE.hasTools(snapshot, recipe, supplies())) return new BookPlacement("missing_tools", 0);
        if (recipe.id().equals(STONE_HAMMER_RECIPE) && row.has("durability_by_material")) {
            var durability = row.getAsJsonObject("durability_by_material");
            var heads = durability.keySet().stream().sorted(
                Comparator.<String>comparingInt(item -> durability.get(item).getAsInt()).reversed()
                    .thenComparing(Comparator.naturalOrder())).toList();
            for (String head : heads) {
                if (materialSources.stream().noneMatch(i -> snapshot.get(i).count() > 0 && snapshot.get(i).item().equals(head))) continue;
                var allowed = new HashSet<>(materialSources);
                allowed.removeIf(i -> durability.has(snapshot.get(i).item()) && !snapshot.get(i).item().equals(head));
                // Extra book clicks can queue more of the same head without trading it for weaker hammers.
                for (int amount : IntStream.of(batch, Math.max(1, previousBatch), 1).distinct().toArray()) {
                    String status = placeIngredients(player, recipe, amount, snapshot, allowed, row);
                    if (status.isEmpty()) return new BookPlacement(status, amount);
                }
            }
        }
        return new BookPlacement(placeIngredients(player, recipe, batch, snapshot, materialSources, row), batch);
    }

    private static String placeIngredients(ServerPlayer player, CraftingEngine.Recipe recipe, int batch,
                                           List<CraftingEngine.Stack> snapshot, Set<Integer> materialSources, JsonObject row) {
        Set<Integer> reserve = new HashSet<>();
        var options = recipe.materialOptions().stream().map(option -> option.stream().map(m -> new CraftingEngine.Ingredient(m.items(), m.count() * batch)).toList()).toList();
        var scaled = new CraftingEngine.Recipe(recipe.id(), recipe.category(), options.getFirst(), recipe.alternatives(), recipe.station(), recipe.result(), options);
        // Reserve a feasible set of actual tools, rather than every item that could serve as one.
        // Quartzite/hornfels can be consumed as stone while a different stone strikes it.
        var trial=new ArrayList<>(snapshot);int virtualOutput=trial.size();
        trial.add(new CraftingEngine.Stack("minecraft:air",0,0,0,64,Set.of(),false,true));
        var allocation=ENGINE.craft(trial,scaled,1,Map.of(),Set.of(recipe.station()),new CraftingEngine.Scope(materialSources,supplies(),Set.of(virtualOutput)));
        if(allocation.crafted()!=1)return "missing_materials_tools_or_space";
        reserve.addAll(allocation.tools().values());
        int[] amounts = ENGINE.prepareMaterials(snapshot, scaled, materialSources, reserve);
        if (amounts == null) return "missing_materials_tools_or_space";
        List<ItemStack> sources = new ArrayList<>(), prepared = new ArrayList<>();
        for(int i = 0; i < SLOT_COUNT; i++) sources.add(stackAt(player, i).copy());
        for(int i = 0; i < SLOT_COUNT; i++) if (amounts[i] > 0) {
            prepared.add(sources.get(i).split(amounts[i]));
        }
        var grid=RecipeLayout.place(row,recipe,prepared,batch);
        if(grid==null)return "missing_materials_tools_or_space";
        List<ItemStack> inventory = new ArrayList<>(sources.subList(9, 45));
        List<ItemStack> pouch = new ArrayList<>(sources.subList(46, 100));
        for(int i = 0; i < 9; i++) {
            var leftover = sources.get(i);
            insert(inventory, leftover);
            if (!insert(pouch, leftover)) return "missing_materials_tools_or_space";
        }
        // Commit only after all nine grid slots and every returned stack fit.
        CraftingGridReturns.remember(player);
        for(int i = 0; i < 36; i++) player.getInventory().setItem(i, inventory.get(i));
        for(int i = 0; i < 54; i++) MaterialPouch.get(player).setItem(i, pouch.get(i));
        for(int i = 0; i < 9; i++) player.inventoryMenu.getCraftSlots().setItem(i, grid.get(i));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,sources.get(100));
        // Cell101 is retired; the native offhand at100 is committed once.
        player.getInventory().setChanged();
        return "";
    }
    public static List<CraftingEngine.Stack> snapshot(ServerPlayer player, CraftingEngine.Recipe recipe) {
        List<CraftingEngine.Stack> slots = new ArrayList<>();
        var outputData=RecipeCatalog.forLevel(player.level()).get(recipe.id());
        ItemStack output = dev.primitivesurvival.painting.PaintRecipes.operation(outputData)||dev.primitivesurvival.food.BreadRecipes.dynamic(outputData)||dev.primitivesurvival.food.StewRecipes.mix(outputData)||dev.primitivesurvival.food.StewRecipes.operation(outputData,"stew_cook")?RecipeCatalog.output(outputData,player.inventoryMenu.getCraftSlots()):RecipeCatalog.item(recipe.result().item()).getDefaultInstance();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            var stack = stackAt(player, slot);
            slots.add(new CraftingEngine.Stack(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), ToolWear.damage(stack),
                ToolWear.maximum(stack), stack.getMaxStackSize(), ToolFunctions.of(stack), ToolFunctions.fragile(stack), ItemStack.isSameItemSameComponents(stack, output)));
        }
        return slots;
    }
    private static ItemStack stackAt(ServerPlayer player, int slot) {
        return slot < 9 ? player.inventoryMenu.getCraftSlots().getItem(slot) : slot < 45 ? player.getInventory().getItem(slot - 9) : slot == 45 ? player.inventoryMenu.getCarried() : slot<100?MaterialPouch.get(player).getItem(slot - 46):slot==100?player.getOffhandItem():ItemStack.EMPTY;
    }
    public static String craft(ServerPlayer player, String id, int count, Map<String, Integer> tools) { return craft(player, id, count, tools, true); }
    public static String craft(ServerPlayer player, String id, int count, Map<String, Integer> tools, boolean quickMove) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return "busy";
        if (!id.equals(selected(player))) return "select_recipe";
        var data = RecipeCatalog.forLevel(player.level()).get(id);
        if (data == null || !RecipeKnowledge.permits(player,id) || !dev.primitivesurvival.tutorial.TutorialRooms.recipeVisible(player,id)) return "unknown_recipe";
        String condition = RecipeConditions.check(player, data);
        if (!condition.isEmpty()) return condition;
        var recipe = RecipeCatalog.resolve(id, data, true);
        recipe=RecipeLayout.forGrid(data,recipe,player.inventoryMenu.getCraftSlots());
        if(recipe==null)return "wrong_layout";
        if(dev.primitivesurvival.equipment.BraceletGems.operation(data))return dev.primitivesurvival.equipment.BraceletGems.craft(player,recipe,quickMove);
        if(dev.primitivesurvival.equipment.HelmetHorns.operation(data))return dev.primitivesurvival.equipment.HelmetHorns.craft(player,data,quickMove);
        if(dev.primitivesurvival.equipment.TrophyFurs.operation(data))return dev.primitivesurvival.equipment.TrophyFurs.craft(player,data,quickMove);
        if(dev.primitivesurvival.combat.Sharpening.operation(data))return dev.primitivesurvival.combat.Sharpening.craft(player,quickMove);
        if(dev.primitivesurvival.metallurgy.MeteoricFinish.operation(data))return dev.primitivesurvival.metallurgy.MeteoricFinish.craft(player,quickMove);
        var craftedOutput=RecipeCatalog.output(data,player.inventoryMenu.getCraftSlots());
        boolean attachTackle = dev.primitivesurvival.equipment.FishingTackle.part(data) != 0;
        Map<String, Integer> selectedTools = new HashMap<>();
        tools.forEach((function, slot) -> selectedTools.put(function, slot >= 0 && slot < 36 ? slot + 9 : -1));
        var before = snapshot(player, recipe);
        var craftScope = scope(quickMove);
        var result = ENGINE.craft(before, recipe, count, selectedTools, Set.of("hand"), craftScope);
        if (result.crafted() == 0) return result.reason();
        List<ItemStack> replacements = new ArrayList<>();
        int broken = 0;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            var next = result.inventory().get(slot);
            if (supplies().contains(slot) && !before.get(slot).functions().isEmpty() && ToolWear.leavesKindling(stackAt(player,slot))) {
                int remainingTools = next.item().equals(before.get(slot).item()) ? next.count() : 0;
                broken += Math.max(0, before.get(slot).count() - remainingTools);
            }
            if (next.equals(before.get(slot))) { replacements.add(stackAt(player, slot).copy()); continue; }
            ItemStack replacement;
            if (next.count() == 0) replacement = ItemStack.EMPTY;
            else if (next.item().equals(before.get(slot).item()) && before.get(slot).count() > 0 && !(next.mergeOutput() && !before.get(slot).mergeOutput())) {
                replacement = stackAt(player, slot).copy();
                replacement.setCount(next.count()); ToolWear.set(replacement, next.damage());
            } else {
                replacement = next.item().equals(recipe.result().item()) ? craftedOutput.copy() : RecipeCatalog.item(next.item()).getDefaultInstance();
                replacement.setCount(next.count());
                if (!attachTackle || !next.item().equals(recipe.result().item())) ToolWear.set(replacement, next.damage());
            }
            if (Embers.is(replacement) && !replacement.has(ModComponents.EMBER_DEADLINE)) Embers.resume(replacement, player.level());
            dev.primitivesurvival.fire.Torches.start(replacement);if(dev.primitivesurvival.fire.Torches.is(replacement))replacement=dev.primitivesurvival.fire.Torches.tick(replacement,dev.primitivesurvival.fire.LightingClock.now());
            dev.primitivesurvival.brewing.PotBrews.start(replacement,player.level());
            replacements.add(replacement);
        }
        var toolSpace = new ArrayList<>(replacements.subList(46, 100));
        var normalSpace = new ArrayList<>(replacements.subList(9, 45));
        if (broken > 0) {
            var fuel = new ItemStack(ModItems.KINDLING, broken);
            insert(normalSpace, fuel); if(!insert(toolSpace, fuel)) return "missing_materials_tools_or_space";
        }
        for(int i = 0; i < 54; i++) replacements.set(i + 46, toolSpace.get(i));
        for(int i = 0; i < 36; i++) replacements.set(i + 9, normalSpace.get(i));
        if(!dev.primitivesurvival.food.BreadRecipes.remainders(data,player,result.crafted(),replacements))return "missing_materials_tools_or_space";
        if(!dev.primitivesurvival.food.StewRecipes.remainders(data,player,result.crafted(),replacements))return "missing_materials_tools_or_space";
        dev.primitivesurvival.combat.PoisonArrows.returnBowl(data, player.inventoryMenu.getCraftSlots(), replacements);
        for(int slot = 0; slot < SLOT_COUNT; slot++) {
            var replacement = replacements.get(slot);
            if (slot < 9) player.inventoryMenu.getCraftSlots().setItem(slot, replacement);
            else if (slot < 45) player.getInventory().setItem(slot - 9, replacement);
            else if(slot == 45) player.inventoryMenu.setCarried(replacement);
            else if(slot<100)MaterialPouch.get(player).setItem(slot - 46, replacement);
            else if(slot==100)player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,replacement);
            // Retired shield cell101 cannot own or duplicate any stack.
        }
        var selection = (SelectedRecipe)player.inventoryMenu;
        selection.primitive$batch(Math.max(0, selection.primitive$batch() - result.crafted()));
        // Commit all material consumption and wear before rolling. Failed crafts and previews cannot pay out.
        RecipeByproducts.roll(RecipeByproducts.read(data), result.crafted(), player.getRandom()::nextDouble).forEach((item, amount) -> {
            var reward = RecipeCatalog.item(item);
            int remaining = amount;
            while (remaining > 0) {
                var stack = reward.getDefaultInstance();
                int size = Math.min(remaining, stack.getMaxStackSize());
                stack.setCount(size); remaining -= size;
                player.getInventory().add(stack);
                if (!stack.isEmpty()) net.minecraft.world.level.block.Block.popResource(player.level(), player.blockPosition(), stack);
            }
        });
        dev.primitivesurvival.tutorial.TutorialRooms.crafted(player,id);
        player.getInventory().setChanged(); refresh(player); player.inventoryMenu.broadcastChanges();
        return "crafted:" + result.crafted();
    }
    public static String commitSingleGridResult(ServerPlayer player, ItemStack result, boolean quickMove, int... inputs) {
        var menu = player.inventoryMenu;
        if (quickMove) {
            var inventory = new net.minecraft.world.SimpleContainer(java.util.stream.IntStream.range(0, 36)
                .mapToObj(i -> player.getInventory().getItem(i).copy()).toArray(ItemStack[]::new));
            if (!MaterialPouch.insert(inventory, result)) return "missing_materials_tools_or_space";
            for (int i = 0; i < 36; i++) player.getInventory().setItem(i, inventory.getItem(i));
        } else {
            if (!menu.getCarried().isEmpty()) return "missing_materials_tools_or_space";
            menu.setCarried(result);
        }
        for (int slot : inputs) menu.getCraftSlots().getItem(slot).shrink(1);
        var selection = (SelectedRecipe) menu;
        selection.primitive$batch(Math.max(0, selection.primitive$batch() - 1));
        player.getInventory().setChanged();
        refresh(player);
        menu.broadcastChanges();
        return "crafted:1";
    }

    private static CraftingEngine.Recipe matching(ServerPlayer player, String id, JsonObject data) {
        if(data==null || !RecipeKnowledge.permits(player,id) || !data.get("station").getAsString().equals("hand"))return null;
        var grid=player.inventoryMenu.getCraftSlots();
        if(dev.primitivesurvival.equipment.HelmetHorns.operation(data)||dev.primitivesurvival.equipment.TrophyFurs.operation(data))
            for(int i=0;i<grid.getContainerSize();i++)if(!RecipeLessons.allowsMaterial(player,data,grid.getItem(i)))return null;
        return RecipeLayout.forGrid(data,RecipeCatalog.resolve(id,data,true),grid);
    }
    /** Prefer a matching book choice; otherwise infer only from server-owned manual inputs. */
    private static void selectManual(ServerPlayer player) {
        var catalog=RecipeCatalog.forLevel(player.level());
        if(player.inventoryMenu.getCraftSlots().isEmpty())return;
        var previous=catalog.get(selected(player));
        if(matching(player,selected(player),previous)!=null &&
            (((SelectedRecipe)player.inventoryMenu).primitive$bookChoice() || !previous.has("shapeless") || !previous.get("shapeless").getAsBoolean()))return;
        String fallback="";
        // Keep shaped patterns first; a larger simple recipe must not be hidden by a one-unit subset.
        // For example, three stacked fibers make rope even while a bow drill could make an ember.
        var order=Comparator.<Map.Entry<String,JsonObject>>comparingInt(entry -> {
            var row=entry.getValue();
            return row.has("shapeless")&&row.get("shapeless").getAsBoolean()?
                -row.getAsJsonArray("materials").asList().stream().mapToInt(value->value.getAsJsonObject().get("count").getAsInt()).sum():Integer.MIN_VALUE;
        }).thenComparing(Map.Entry::getKey);
        for(var entry:catalog.entrySet().stream().filter(e->e.getValue().get("station").getAsString().equals("hand")).sorted(order).toList()) {
            if(!RecipeKnowledge.known(player).contains(entry.getKey()))continue;
            var recipe=matching(player,entry.getKey(),entry.getValue());
            if(recipe==null)continue;
            if(fallback.isEmpty())fallback=entry.getKey();
            if(RecipeConditions.check(player,entry.getValue()).isEmpty() && toolsAvailable(player,recipe,null,Set.of())) {
                fallback=entry.getKey();break;
            }
        }
        if(!fallback.isEmpty()) {
            var selection=(SelectedRecipe)player.inventoryMenu;
            selection.primitive$select(fallback);selection.primitive$batch(0);selection.primitive$bookChoice(false);
        }
    }
    public static void refresh(ServerPlayer player) {
        ItemStack preview = ItemStack.EMPTY;
        if(player.isAlive() && !player.isSpectator())selectManual(player);
        var data = RecipeCatalog.forLevel(player.level()).get(selected(player));
        if (data != null && player.isAlive() && !player.isSpectator() && RecipeConditions.check(player, data).isEmpty()) {
            var recipe=matching(player,selected(player),data);
            if(recipe==null){player.inventoryMenu.getResultSlot().set(ItemStack.EMPTY);return;}
            var input = new ArrayList<>(snapshot(player, recipe));
            input.set(45, new CraftingEngine.Stack("minecraft:air", 0, 0, 64, 64, Set.of(), false, true));
            if (ENGINE.craft(input, recipe, 1, Map.of(), Set.of("hand"), scope(false)).crafted() == 1) {
                preview = RecipeCatalog.output(data,player.inventoryMenu.getCraftSlots());
            }
        }
        player.inventoryMenu.getResultSlot().set(preview);
    }
    public static void sync(ServerPlayer player, String status) {
        RecipeKnowledge.discover(player);
        refresh(player); player.inventoryMenu.broadcastChanges();
        // Repair a cleared client preview even when the server's cached slot has not changed.
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
            player.inventoryMenu.containerId, player.inventoryMenu.incrementStateId(), 0,
            player.inventoryMenu.getResultSlot().getItem().copy()));
        var message = RecipeBookPackets.message(player.inventoryMenu);
        message.addProperty("status", status); message.addProperty("selected", RecipeKnowledge.bookVisible(player,selected(player))?RecipeCatalog.bookGroup(selected(player)):"");
        JsonArray rows = new JsonArray();
        RecipeCatalog.bookEntries().forEach(entry -> {
            if (!entry.getValue().get("station").getAsString().equals("hand")) return;
            if (!RecipeKnowledge.known(player).contains(entry.getKey())) return;
            if(!RecipeCatalog.bookGroup(entry.getKey()).equals(entry.getKey()))return;
            String active=bookVariant(player,entry.getKey(),"");
            if (!RecipeKnowledge.bookVisible(player,active)) return;
            if(RecipeCatalog.bookGroup(selected(player)).equals(entry.getKey())&&RecipeKnowledge.bookVisible(player,selected(player))&&matching(player,selected(player),RecipeCatalog.forLevel(player.level()).get(selected(player)))!=null)active=selected(player);
            var data=RecipeCatalog.forLevel(player.level()).get(active);var recipe=RecipeCatalog.resolve(active,data,true);
            var row = dev.primitivesurvival.tutorial.TutorialRooms.bookRow(player,entry.getKey(),active);
            var availableResults=new JsonArray();
            for(String variant:RecipeCatalog.bookVariants(entry.getKey())){
                var option=RecipeCatalog.forLevel(player.level()).get(variant);
                if(RecipeKnowledge.bookVisible(player,variant)&&RecipeConditions.check(player,option).isEmpty()&&canDiscover(player,RecipeCatalog.resolve(variant,option,true))){
                    var output=option.getAsJsonObject("result").get("item");if(!availableResults.contains(output))availableResults.add(output.deepCopy());
                }
            }
            row.addProperty("available",!availableResults.isEmpty());row.add("available_results",availableResults);
            row.addProperty("tools_available",toolsAvailable(player,recipe,null,Set.of()));
            row.add("missing_tools",missingTools(player,recipe,null,Set.of()));
            rows.add(row);
        });
        message.add("recipes", rows);
        if (message.toString().length() > 1048576) throw new IllegalStateException("Catalog sync limit exceeded");
        ServerPlayNetworking.send(player, new HandPayloads.Sync(message.toString()));
    }
}
