package dev.primitivesurvival.crafting;

import dev.primitivesurvival.dimensions.EraTechnology;

import com.google.gson.*;
import java.util.*;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import dev.primitivesurvival.PrimitiveSurvival;

public final class RecipeCatalog {
    public static final String HEARTH_EMBER="primitive_survival:hearth_ember";
    private static volatile Map<String, JsonObject> recipes = Map.of();
    private static volatile Map<String,String> bookGroups=Map.of();
    private static volatile Map<String,JsonObject> primitiveRecipes=Map.of();
    public static Map<String, JsonObject> all() { return recipes; }
    public static Map<String,JsonObject> forLevel(net.minecraft.world.level.LevelAccessor level){
        return level!=null&&dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level)?primitiveRecipes:recipes;
    }
    private static void publish(Map<String,JsonObject> catalog){
        var realistic=new TreeMap<String,JsonObject>();
        catalog.forEach((id,original)->{
            // The six-herb layout produces only the ultimate potion in this era.
            if(id.equals("primitive_survival:brewing/infuse_chili_tea_coca_ginseng_willow_reishi"))return;
            var row=original;
            if(id.equals("primitive_survival:brewing/ultimate")){
                row=original.deepCopy();
                var six=catalog.get("primitive_survival:brewing/infuse_chili_tea_coca_ginseng_willow_reishi");
                for(String key:List.of("herbs","materials","layouts"))row.add(key,six.get(key).deepCopy());
                validate(id,row);
            }
            if(unavailable(row.getAsJsonObject("result").get("item")))return;
            for(var entry:row.getAsJsonArray("materials")){
                var ingredient=entry.getAsJsonObject();
                if(ingredient.has("item")&&unavailable(ingredient.get("item")))return;
                if(ingredient.has("items")&&ingredient.getAsJsonArray("items").asList().stream().allMatch(RecipeCatalog::unavailable))return;
            }
            realistic.put(id,row);
        });
        primitiveRecipes=Map.copyOf(realistic);
        recipes=catalog;
    }
    private static boolean unavailable(JsonElement id){
        return dev.primitivesurvival.difficulty.EraContent.hidden(Identifier.parse(id.getAsString()));
    }
    public static String bookGroup(String id){return bookGroups.getOrDefault(id,id);}
    public static String bookChoice(String id,String current,java.util.function.Predicate<String> ready){
        var options=bookVariants(id);if(options.contains(current)&&ready.test(current))return current;
        return options.stream().filter(ready).findFirst().orElse(id);
    }
    /** A rotating card may suggest a variant. Only the server decides which ones are usable. */
    public static String bookChoice(String id,String current,String preferred,java.util.function.Predicate<String> ready){
        if(!preferred.isEmpty() && recipes.containsKey(id) && recipes.get(id).has("book_cycle_recipe")
                && bookVariants(id).contains(preferred) && ready.test(preferred))return preferred;
        return bookChoice(id,current,ready);
    }
    public static List<String> bookVariants(String id){var row=recipes.get(id);return row!=null&&row.has("book_variants")?row.getAsJsonArray("book_variants").asList().stream().map(JsonElement::getAsString).toList():List.of(id);}
    public static JsonObject bookRow(String id,String active){
        return bookRow(id,active,variant->true);
    }
    public static JsonObject bookRow(String id,String active,java.util.function.Predicate<String> allowed){
        return bookRow(recipes,id,active,allowed);
    }
    public static JsonObject bookRow(Map<String,JsonObject> catalog,String id,String active,java.util.function.Predicate<String> allowed){
        var main=catalog.get(id);var row=catalog.get(active).deepCopy();row.addProperty("id",id);
        row.remove("book_variants");
        if(main.has("book_variants")){
            var options=new JsonArray();
            for(String variant:bookVariants(id))if(allowed.test(variant)){
                var option=catalog.get(variant).deepCopy();option.remove("book_variants");
                if(main.has("book_cycle_recipe"))option.addProperty("book_id",variant);
                options.add(option);
            }
            row.add("book_requirements",options);
        }
        if(main.has("book_interchangeable")){row.addProperty("book_interchangeable",true);row.add("recipe_label",main.get("recipe_label"));if(main.has("book_cycle_layout"))row.add("book_cycle_layout",main.get("book_cycle_layout"));}
        return row;
    }

    /** Display order only: keep manual recipe matching and server crafting priorities unchanged. */
    public static java.util.stream.Stream<Map.Entry<String, JsonObject>> bookEntries() {
        return recipes.entrySet().stream().filter(entry -> (!entry.getValue().has("book_hidden") ||
            !entry.getValue().get("book_hidden").getAsBoolean())).sorted(Comparator
            .<Map.Entry<String, JsonObject>>comparingInt(entry -> {
                var row=entry.getValue();if(RecipeBookPresentation.cooking(row))return 3;
                return row.get("category").getAsString().equals("building")||row.getAsJsonObject("result").get("item").getAsString().endsWith("_planks")?1:0;
            }).thenComparingInt(entry -> {
                var row = entry.getValue();
                if (row.get("category").getAsString().equals("coating") ||
                    row.has("operation") && row.get("operation").getAsString().equals("resin_coat")) return Integer.MAX_VALUE;
                return row.has("book_order") ? row.get("book_order").getAsInt() : Integer.MAX_VALUE - 1;
            }).thenComparing(Map.Entry::getKey));
    }

    /** Presentation only; retain imported recipe IDs for manual cooking and saved selections. */
    private static void hearthBookOrder(Map<String, JsonObject> loaded, net.minecraft.server.packs.resources.ResourceManager manager) {
        var path = Identifier.fromNamespaceAndPath(PrimitiveSurvival.MOD_ID, "recipe_book/hearth_order.json");
        try (var reader = manager.getResourceOrThrow(path).openAsReader()) {
            var policy = JsonParser.parseReader(reader).getAsJsonObject();
            Set<String> seen = new HashSet<>();
            int rank = 0;
            for (var group : policy.getAsJsonArray("groups")) for (var value : group.getAsJsonObject().getAsJsonArray("recipes")) {
                String id = value.getAsString(); Identifier.parse(id);
                if (!seen.add(id)) throw new IllegalArgumentException("Duplicate hearth book entry: " + id);
                var row = loaded.get(id);
                if (row != null) row.addProperty("book_order", rank);
                rank++;
            }
            for (var value : policy.getAsJsonArray("hidden")) {
                String id = value.getAsString(); Identifier.parse(id);
                if (!seen.add(id)) throw new IllegalArgumentException("Conflicting hearth book entry: " + id);
                var row = loaded.get(id);
                if (row != null) row.addProperty("book_hidden", true);
            }
        } catch (Exception e) { throw new IllegalArgumentException("Failed to load hearth book order " + path, e); }
    }

    private static void bookOrder(Map<String, JsonObject> loaded, net.minecraft.server.packs.resources.ResourceManager manager) {
        var path = Identifier.fromNamespaceAndPath(PrimitiveSurvival.MOD_ID, "recipe_book/order.json");
        try (var reader = manager.getResourceOrThrow(path).openAsReader()) {
            var policy = JsonParser.parseReader(reader).getAsJsonObject();var groups=policy.getAsJsonArray("groups");
            Set<String> seen = new HashSet<>();
            int rank = 0;
            for (var group : groups) for (var value : group.getAsJsonObject().getAsJsonArray("recipes")) {
                String id = value.getAsString();
                Identifier.parse(id);
                if (!seen.add(id)) throw new IllegalArgumentException("Duplicate recipe book entry: " + id);
                var row = loaded.get(id);
                // Packs may remove recipes; unlisted/new recipes stay visible before coatings.
                if (row != null) row.addProperty("book_order", rank);
                rank++;
            }
            if(policy.has("variants"))for(var group:policy.getAsJsonArray("variants")){var ids=group.getAsJsonArray();var main=loaded.get(ids.get(0).getAsString());if(main==null)continue;main.add("book_variants",ids.deepCopy());for(int i=1;i<ids.size();i++){var other=loaded.get(ids.get(i).getAsString());if(other!=null)other.addProperty("book_hidden",true);}}
            if(policy.has("interchangeable_variants"))for(var value:policy.getAsJsonArray("interchangeable_variants")){
                var group=value.getAsJsonObject();var ids=group.getAsJsonArray("recipes");var main=loaded.get(ids.get(0).getAsString());if(main==null)continue;
                main.add("book_variants",ids.deepCopy());main.addProperty("book_interchangeable",true);main.add("recipe_label",group.get("label"));if(group.has("cycle_layout"))main.add("book_cycle_layout",group.get("cycle_layout"));
                if(group.has("cycle_recipe")&&group.get("cycle_recipe").getAsBoolean()){
                    main.addProperty("book_cycle_layout",true);
                    main.addProperty("book_cycle_recipe",true);
                }
                for(int i=1;i<ids.size();i++){var other=loaded.get(ids.get(i).getAsString());if(other!=null)other.addProperty("book_hidden",true);}
            }
        } catch (Exception e) { throw new IllegalArgumentException("Failed to load recipe book order " + path, e); }
    }

    public static void initialize() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(RecipeCatalog::cooking);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> { if(success) cooking(server); });
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(
            Identifier.fromNamespaceAndPath(PrimitiveSurvival.MOD_ID, "hand_recipes"), new SimpleReloadListener<Map<String, JsonObject>>() {
                @Override protected Map<String, JsonObject> prepare(PreparableReloadListener.SharedState state) {
                    Map<String, JsonObject> loaded = new TreeMap<>();
                    state.resourceManager().listResources("hand_recipes", id -> id.getPath().endsWith(".json")).forEach((path, resource) -> {
                        try (var reader = resource.openAsReader()) {
                            String id = path.getNamespace() + ":" + path.getPath().substring("hand_recipes/".length(), path.getPath().length() - 5);
                            var data = JsonParser.parseReader(reader).getAsJsonObject();
                            if (EraTechnology.deviceOutput(item(data.getAsJsonObject("result").get("item").getAsString()))) return;
                            validate(id, data);
                            loaded.put(id, data);
                        } catch (Exception e) { throw new IllegalArgumentException("Failed to load hand recipe " + path, e); }
                    });
                    bookOrder(loaded, state.resourceManager());
                    return Map.copyOf(loaded);
                }
                @Override protected void apply(Map<String, JsonObject> loaded, PreparableReloadListener.SharedState state) {
                    var groups=new HashMap<String,String>();
                    loaded.forEach((id,row)->{if(row.has("book_variants"))for(var value:row.getAsJsonArray("book_variants")){
                        String variant=value.getAsString();var other=loaded.get(variant);
                        if(other==null||!other.get("station").equals(row.get("station"))||!row.has("book_interchangeable")&&!row.getAsJsonObject("result").equals(other.getAsJsonObject("result"))||groups.putIfAbsent(variant,id)!=null)throw new IllegalArgumentException("Invalid recipe book variant: "+variant);
                    }});
                    bookGroups=Map.copyOf(groups);
                    publish(loaded);
                    PrimitiveSurvival.LOGGER.info("Loaded {} primitive hand recipes", loaded.size());
                }
            });
    }

    private static void cooking(net.minecraft.server.MinecraftServer server) {
        Map<String, JsonObject> combined = new TreeMap<>(recipes);
        combined.entrySet().removeIf(e -> e.getValue().has("native_recipe"));
        for(var holder : server.getRecipeManager().getRecipes()) {
            if (holder.value().getType() != net.minecraft.world.item.crafting.RecipeType.SMELTING) continue;
            var cooking = (net.minecraft.world.item.crafting.AbstractCookingRecipe)holder.value();
            var inputs = cooking.input().items()
                .filter(i -> !isPaleOak(BuiltInRegistries.ITEM.getKey(i.value()))
                    && !dev.primitivesurvival.world.VanillaReplacements.retiredOre(i.value())
                    && !dev.primitivesurvival.world.VanillaReplacements.removed(i.value())).toList();
            if(inputs.isEmpty()) continue;
            if(inputs.stream().anyMatch(i->i.value()==net.minecraft.world.item.Items.ANCIENT_DEBRIS))continue;
            var output = cooking.assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(inputs.getFirst().value().getDefaultInstance()));
            if(output.isEmpty() || output.is(net.minecraft.world.item.Items.REDSTONE)
                    || EraTechnology.deviceOutput(output.getItem())) continue;
            var row = new JsonObject(); row.addProperty("category", "smelting"); row.addProperty("station", "furnace");
            // Native cooking is shared by the two hearths; the old furnace catalog stays available for saved containers.
            row.addProperty("native_recipe", holder.id().identifier().toString()); row.addProperty("cooking_time", cooking.cookingTime());
            row.addProperty("experience",cooking.experience());
            var ingredient = new JsonObject(); var ids = new JsonArray();
            inputs.forEach(i -> ids.add(BuiltInRegistries.ITEM.getKey(i.value()).toString())); ingredient.add("items", ids); ingredient.addProperty("count", 1);
            var materials = new JsonArray(); materials.add(ingredient); row.add("materials", materials);
            var tools = new JsonArray(); tools.add(new JsonObject()); row.add("tools", tools);
            var result = new JsonObject(); result.addProperty("item", BuiltInRegistries.ITEM.getKey(output.getItem()).toString()); result.addProperty("count", output.getCount()); row.add("result", result);
            combined.put("primitive_survival:furnace/" + holder.id().identifier().getNamespace() + "/" + holder.id().identifier().getPath(), row);
            var hearth=row.deepCopy();hearth.addProperty("station","hearth");hearth.addProperty("duration",cooking.cookingTime());
            hearth.add("layouts",JsonParser.parseString("[[{\"slot\":4,\"ingredient\":0,\"count\":1}]]"));
            // Reduction produces iron fragments; bloom consolidation is a separate nine-cell large-hearth recipe.
            if(output.is(net.minecraft.world.item.Items.IRON_INGOT))hearth.getAsJsonObject("result").addProperty("item","primitive_survival:iron_piece");
            combined.put("primitive_survival:hearth/" + holder.id().identifier().getNamespace() + "/" + holder.id().identifier().getPath(), hearth);
        }
        var fire=combined.get("primitive_survival:ember");
        if(fire!=null){var hearth=fire.deepCopy();hearth.addProperty("station","hearth");hearth.remove("shapeless");hearth.addProperty("duration",1);validate(HEARTH_EMBER,hearth);combined.put(HEARTH_EMBER,hearth);}
        hearthBookOrder(combined, server.getResourceManager());
        var groups=new HashMap<>(bookGroups);
        groups.entrySet().removeIf(e->e.getKey().startsWith("primitive_survival:hearth/")||e.getKey().startsWith("primitive_survival:furnace/")||e.getKey().startsWith("primitive_survival:kiln_"));
        for(String station:List.of("hearth","furnace")){
            var ids=combined.entrySet().stream().filter(e->e.getValue().get("station").getAsString().equals(station)&&e.getValue().getAsJsonObject("result").get("item").getAsString().equals("minecraft:charcoal")).map(Map.Entry::getKey).sorted(Comparator.comparing((String id)->!id.endsWith("/minecraft/charcoal")).thenComparing(id->id)).toList();
            if(ids.isEmpty())continue;String main=ids.getFirst();var variants=new JsonArray();
            for(String id:ids){variants.add(id);groups.put(id,main);combined.get(id).addProperty("book_hidden",!id.equals(main));}
            var row=combined.get(main);row.add("book_variants",variants);row.addProperty("book_interchangeable",true);row.addProperty("recipe_label","item.minecraft.charcoal");
            row.addProperty("book_order",ids.stream().map(combined::get).filter(v->v.has("book_order")).mapToInt(v->v.get("book_order").getAsInt()).min().orElse(Integer.MAX_VALUE-1));
        }
        bookGroups=Map.copyOf(groups);
        combined.values().forEach(row->{if(row.get("station").getAsString().matches("hearth|large_hearth|furnace")&&(item(row.getAsJsonObject("result").get("item").getAsString()).getDefaultInstance().has(net.minecraft.core.component.DataComponents.FOOD)||row.has("operation")&&row.get("operation").getAsString().equals("stew_cook")))row.addProperty("book_cooking",true);});
        publish(Map.copyOf(combined));
    }

    public static void validate(String id, JsonObject data) {
        Item result = item(data.getAsJsonObject("result").get("item").getAsString());
        if (BuiltInRegistries.ITEM.getKey(result).toString().equals("minecraft:crafting_table")) throw new IllegalArgumentException("Crafting tables are disabled");
        var resolved=resolve(id, data, false);
        if(data.has("shapeless") && data.get("shapeless").getAsBoolean() && !resolved.station().equals("hand")){
            boolean freeHearth=resolved.station().equals("large_hearth") &&
                (!RecipeCatalysts.indices(data).isEmpty() || id.equals("primitive_survival:netherite_ingot"));
            if(!freeHearth)throw new IllegalArgumentException("Unsupported free placement at this station: "+id);
        }
        if(data.has("operation")&&data.get("operation").getAsString().equals("resin_coat"))throw new IllegalArgumentException("Resin coating is retired");
        RecipeCatalysts.validate(data);
        RecipeLayout.separateMaterials(data,resolved.materials());
        if(Set.of("fermentation_vat","copper_still").contains(resolved.station())){
            int duration=data.has("duration")?data.get("duration").getAsInt():0;
            if(duration<1||duration>30000||data.has("material_options")||data.has("allow_translation")&&data.get("allow_translation").getAsBoolean()||resolved.alternatives().stream().anyMatch(option->!option.isEmpty()))throw new IllegalArgumentException("Invalid timed brewing recipe: "+id);
            RecipeLayout.cells(data,0,resolved.materials());
            if(data.has("remainder")){var remainder=data.getAsJsonObject("remainder");item(remainder.get("item").getAsString());int count=remainder.get("count").getAsInt();if(count<1||count>64)throw new IllegalArgumentException("Brewing remainder: "+id);}
            if(data.has("water_slots"))for(var slot:data.getAsJsonArray("water_slots"))if(slot.getAsInt()<0||slot.getAsInt()>8)throw new IllegalArgumentException("Water cell: "+id);
        }
        RecipeByproducts.read(data).forEach(entry -> item(entry.item()));
        if(data.has("durability_by_material"))data.getAsJsonObject("durability_by_material").entrySet().forEach(entry->{
            item(entry.getKey());int durability=entry.getValue().getAsInt();
            if(durability<1||durability>4096)throw new IllegalArgumentException("Invalid crafted durability: "+id);
        });
    }

    /** Read only server-owned grid materials; preserve the item ID and store native wear components. */
    public static net.minecraft.world.item.ItemStack output(JsonObject data, net.minecraft.world.Container grid) {
        if(dev.primitivesurvival.records.ClayTablets.firing(data))return dev.primitivesurvival.records.ClayTablets.output(data,grid);
        if(dev.primitivesurvival.equipment.BraceletGems.operation(data))return dev.primitivesurvival.equipment.BraceletGems.output(data,grid);
        if(dev.primitivesurvival.equipment.HelmetHorns.operation(data))return dev.primitivesurvival.equipment.HelmetHorns.output(data,grid);
        if(dev.primitivesurvival.equipment.TrophyFurs.operation(data))return dev.primitivesurvival.equipment.TrophyFurs.output(data,grid);
        int tackle = dev.primitivesurvival.equipment.FishingTackle.part(data);
        if (tackle != 0) return dev.primitivesurvival.equipment.FishingTackle.output(tackle, grid);
        var resumedTorch=dev.primitivesurvival.fire.Torches.output(data,grid);if(!resumedTorch.isEmpty())return resumedTorch;
        var paint=dev.primitivesurvival.painting.PaintRecipes.output(data,grid);if(!paint.isEmpty())return paint;
        var bread=dev.primitivesurvival.food.BreadRecipes.output(data,grid);if(!bread.isEmpty())return bread;
        var stew=dev.primitivesurvival.food.StewRecipes.output(data,grid);if(!stew.isEmpty())return stew;
        if(dev.primitivesurvival.combat.Sharpening.operation(data))return dev.primitivesurvival.combat.Sharpening.output(data,grid);
        if(dev.primitivesurvival.metallurgy.MeteoricFinish.operation(data))return dev.primitivesurvival.metallurgy.MeteoricFinish.output(data,grid);
        var pipe=dev.primitivesurvival.tobacco.Tobacco.output(data,grid);if(!pipe.isEmpty())return pipe;
        var lantern=dev.primitivesurvival.fire.Lanterns.output(data,grid);if(!lantern.isEmpty())return lantern;
        var result=data.getAsJsonObject("result");
        var stack=item(result.get("item").getAsString()).getDefaultInstance();stack.setCount(result.get("count").getAsInt());
        if(stack.getItem() instanceof dev.primitivesurvival.combat.JavelinItem javelin){
            for(int i=0;i<grid.getContainerSize();i++)if(grid.getItem(i).is(javelin.spear())){
                dev.primitivesurvival.combat.Javelins.load(stack,grid.getItem(i));break;
            }
        }
        if(data.has("durability_by_material")) {
            var values=data.getAsJsonObject("durability_by_material");
            for(int i=0;i<grid.getContainerSize();i++) {
                String key=BuiltInRegistries.ITEM.getKey(grid.getItem(i).getItem()).toString();
                if(values.has(key)){
                    stack.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE,values.get(key).getAsInt());
                    if(stack.is(dev.primitivesurvival.ModItems.STONE_HAMMER)&&key.matches("primitive_survival:(stone|granite|quartzite|basalt|hornfels)_pebble"))
                        stack.set(dev.primitivesurvival.ModComponents.STONE_MATERIAL,key.substring("primitive_survival:".length(),key.length()-"_pebble".length()));
                    break;
                }
            }
        }
        dev.primitivesurvival.brewing.BrewingItems.decorate(data,stack);
        return stack;
    }

    public static CraftingEngine.Recipe resolve(String id, JsonObject data, boolean resolveTags) {
        List<CraftingEngine.Ingredient> materials = materials(data.getAsJsonArray("materials"), resolveTags);
        List<List<CraftingEngine.Ingredient>> materialOptions = new ArrayList<>();
        materialOptions.add(materials);
        if (data.has("material_options")) for (var option : data.getAsJsonArray("material_options")) materialOptions.add(materials(option.getAsJsonArray(), resolveTags));
        List<Map<String, Integer>> options = new ArrayList<>();
        for (var entry : data.getAsJsonArray("tools")) {
            Map<String, Integer> functions = new HashMap<>();
            entry.getAsJsonObject().entrySet().forEach(e -> {
                if (!e.getKey().matches("[a-z][a-z0-9_]{0,31}")) throw new IllegalArgumentException("Invalid tool function");
                functions.put(e.getKey(), e.getValue().getAsInt());
            });
            options.add(functions);
        }
        var result = data.getAsJsonObject("result");
        var outputItem = item(result.get("item").getAsString());
        // Item components are bound after reload preparation in 26.3.
        var output = resolveTags ? outputItem.getDefaultInstance() : null;
        var stack = new CraftingEngine.Stack(BuiltInRegistries.ITEM.getKey(outputItem).toString(), result.get("count").getAsInt(),
            0, output == null ? 0 : output.getMaxDamage(), output == null ? 99 : output.getMaxStackSize(),
            output == null ? Set.of() : ToolFunctions.of(output), output != null && ToolFunctions.fragile(output), true);
        return new CraftingEngine.Recipe(id, data.get("category").getAsString(), materials, options, data.get("station").getAsString(), stack, materialOptions);
    }
    static List<CraftingEngine.Ingredient> materials(JsonArray entries, boolean resolveTags) {
        List<CraftingEngine.Ingredient> materials = new ArrayList<>();
        for (var entry : entries) {
            var material = entry.getAsJsonObject();
            Set<String> ids = new HashSet<>();
            if (material.has("items")) for(var id : material.getAsJsonArray("items")) ids.add(BuiltInRegistries.ITEM.getKey(item(id.getAsString())).toString());
            else if (material.has("item")) ids.add(BuiltInRegistries.ITEM.getKey(item(material.get("item").getAsString())).toString());
            else {
                String tagName = material.get("tag").getAsString();
                if (resolveTags) BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(tagName)))
                    .forEach(holder -> {
                        var id = BuiltInRegistries.ITEM.getKey(holder.value());
                        if (!isPaleOak(id)) ids.add(id.toString());
                    });
                if (ids.isEmpty()) ids.add("primitive_survival:unresolved_tag/" + Identifier.parse(tagName).getPath());
            }
            materials.add(new CraftingEngine.Ingredient(ids, material.get("count").getAsInt()));
        }
        return List.copyOf(materials);
    }

    private static boolean isPaleOak(Identifier item) {
        String path = item.getPath();
        return item.getNamespace().equals("minecraft")
            && (path.startsWith("pale_oak_") || path.startsWith("stripped_pale_oak_"));
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalArgumentException("Unknown item: " + id));
    }
}
