package dev.primitivesurvival.crafting;

import com.mojang.serialization.Codec;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;

/** Mod-added recipes are always visible; imported vanilla recipes retain silent discovery. */
public final class RecipeKnowledge {
    public static final AttachmentType<Set<String>> KNOWN = AttachmentRegistry.create(
        Identifier.parse("primitive_survival:known_recipes"), builder -> builder
            .initializer(Set::of).persistent(Codec.STRING.listOf().xmap(Set::copyOf, ArrayList::new)).copyOnDeath());
    private static final AttachmentType<Set<String>> LESSONS = AttachmentRegistry.create(
        Identifier.parse("primitive_survival:recipe_lessons"), builder -> builder
            .initializer(Set::of).persistent(Codec.STRING.listOf().xmap(Set::copyOf, ArrayList::new)).copyOnDeath());

    public static boolean hasLesson(ServerPlayer player, RecipeLessons lesson) {
        return player != null && player.getAttachedOrElse(LESSONS, Set.of()).contains(lesson.id);
    }

    public static void learn(ServerPlayer player, RecipeLessons lesson) {
        if(lesson==RecipeLessons.NETHER_FLASK&&dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(player.level()))return;
        var learned = new HashSet<>(player.getAttachedOrElse(LESSONS, Set.of()));
        if (learned.add(lesson.id)) player.setAttached(LESSONS, Set.copyOf(learned));
    }

    public static boolean permits(ServerPlayer player, String id) {
        if(player!=null&&!RecipeCatalog.forLevel(player.level()).containsKey(id))return false;
        var required = RecipeLessons.required(id);
        return required == null || hasLesson(player, required);
    }

    private static final AttachmentType<Boolean> NETHER_VISIT=AttachmentRegistry.create(
        Identifier.parse("primitive_survival:visited_nether"),builder->builder.persistent(Codec.BOOL).copyOnDeath());

    public static boolean netherWoodVisible(ServerPlayer player){
        if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(player.level()))return false;
        if(player.getAttachedOrElse(NETHER_VISIT,false))return true;
        if(player.level().dimension()!=net.minecraft.world.level.Level.NETHER)return false;
        player.setAttached(NETHER_VISIT,true);
        VISIBLE.remove(player); // also invalidate the navigation snapshot keyed by the known set
        return true;
    }

    /** Discovery affects the book, not pre-existing manual recipes or the shared registry. */
    public static boolean bookVisible(ServerPlayer player,String id){
        if(!permits(player,id))return false;
        var row=RecipeCatalog.forLevel(player.level()).get(id);
        return !row.has("requires_nether_visit")||!row.get("requires_nether_visit").getAsBoolean()||netherWoodVisible(player);
    }

    public static com.google.gson.JsonObject bookRow(ServerPlayer player,String id,String active){
        var row=RecipeCatalog.bookRow(RecipeCatalog.forLevel(player.level()),id,active,v->bookVisible(player,v));
        // Shared wood tags must not advertise Nether wood before the first visit.
        if(!netherWoodVisible(player))row.addProperty("book_hide_nether_wood",true);
        return row;
    }

    private record Seen(List<ItemStack> stacks, List<net.minecraft.core.component.DataComponentPatch> components, Object catalog) {}
    private static final Map<ServerPlayer, Seen> LAST = new WeakHashMap<>();
    private static final Set<DataComponentType<?>> VOLATILE = Set.of(DataComponents.DAMAGE,
        dev.primitivesurvival.ModComponents.STONE_WEAR,dev.primitivesurvival.ModComponents.EMBER_DEADLINE,
        dev.primitivesurvival.ModComponents.TORCH_DEADLINE,dev.primitivesurvival.ModComponents.RESIN_WEAR);
    private static final java.util.function.Predicate<DataComponentType<?>> VOLATILE_COMPONENT=VOLATILE::contains;
    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(RecipeKnowledge::discover));
    }
    private record Visibility(Set<String> discovered,Set<String> learned,Object catalog,int room,int stage,Set<String> visible) {}
    private static final Map<ServerPlayer,Visibility> VISIBLE=new WeakHashMap<>();
    public static boolean automatic(String id,com.google.gson.JsonObject data) {
        String origin=data.has("native_recipe")?data.get("native_recipe").getAsString():id;
        return Identifier.parse(origin).getNamespace().equals(dev.primitivesurvival.PrimitiveSurvival.MOD_ID);
    }
    public static Set<String> known(ServerPlayer player) {
        var saved=player.getAttachedOrCreate(KNOWN);var learned=player.getAttachedOrElse(LESSONS, Set.of());var catalog=RecipeCatalog.forLevel(player.level());var previous=VISIBLE.get(player);
        int room=dev.primitivesurvival.tutorial.TutorialRooms.context(player);int stage=dev.primitivesurvival.tutorial.TutorialRooms.recipeStage(player);
        if(previous!=null&&previous.discovered==saved&&previous.learned==learned&&previous.catalog==catalog&&previous.room==room&&previous.stage==stage)return previous.visible;
        var visible=new HashSet<>(saved);
        catalog.forEach((id,data)->{if(automatic(id,data))visible.add(id);});
        visible.removeIf(id->!permits(player,id));
        if(room!=dev.primitivesurvival.tutorial.TutorialLessons.NORMAL)visible.removeIf(id->!dev.primitivesurvival.tutorial.TutorialRooms.recipeVisible(player,id));
        var result=Set.copyOf(visible);VISIBLE.put(player,new Visibility(saved,learned,catalog,room,stage,result));return result;
    }
    public static void discover(ServerPlayer player) {
        if(player.level().dimension()==net.minecraft.world.level.Level.NETHER)netherWoodVisible(player);
        var last = LAST.get(player);
        boolean changed = last == null || last.catalog != RecipeCatalog.forLevel(player.level());
        if (!changed) for (int i = 0; i < 100; i++) if (!possessionMatches(slot(player,i),last.stacks.get(i),last.components.get(i))) { changed = true; break; }
        if (!changed) return;
        var snapshot=new ArrayList<ItemStack>(100);
        var components=new ArrayList<net.minecraft.core.component.DataComponentPatch>(100);
        for(int i=0;i<100;i++){
            var copy=slot(player,i).copy();
            if(!copy.isEmpty())for(var type:VOLATILE)copy.remove(type);
            snapshot.add(copy);
            components.add(copy.getComponentsPatch().forget(VOLATILE_COMPONENT));
        }
        LAST.put(player, new Seen(List.copyOf(snapshot),List.copyOf(components),RecipeCatalog.forLevel(player.level())));
        Set<String> known = new HashSet<>(player.getAttachedOrCreate(KNOWN));
        for (var entry : RecipeCatalog.forLevel(player.level()).entrySet()) {
            if (RecipeLessons.required(entry.getKey())!=null || automatic(entry.getKey(),entry.getValue()) || known.contains(entry.getKey())) continue;
            var recipe = RecipeCatalog.resolve(entry.getKey(), entry.getValue(), true);
            if (HandCrafting.canDiscover(player, recipe)) known.add(entry.getKey());
        }
        if (!known.equals(player.getAttachedOrCreate(KNOWN))) player.setAttached(KNOWN, Set.copyOf(known));
    }
    private static ItemStack slot(ServerPlayer player,int i){
        if(i<9)return player.inventoryMenu.getCraftSlots().getItem(i);
        if(i<45)return player.getInventory().getItem(i-9);
        if(i<99)return dev.primitivesurvival.storage.MaterialPouch.get(player).getItem(i-45);
        return player.getOffhandItem();
    }
    /** Compare live data without cloning 100 stacks every tick; snapshots remain immutable. */
    private static boolean possessionMatches(ItemStack current,ItemStack previous,net.minecraft.core.component.DataComponentPatch normalized){
        if(current.isEmpty()||previous.isEmpty())return current.isEmpty()&&previous.isEmpty();
        if(current.getItem()!=previous.getItem()||current.getCount()!=previous.getCount())return false;
        // Same-item stacks share immutable item defaults. Inspect only their overrides,
        // avoiding the merged default-component key sets as well as stack copies.
        var changes=current.getComponentsPatch();
        return changes.equals(normalized)||changes.forget(VOLATILE_COMPONENT).equals(normalized);
    }
}
