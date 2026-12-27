package dev.primitivesurvival.metallurgy;

import com.google.gson.JsonObject;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.tutorial.TutorialRooms;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Large hearth only. Select exactly one layout, or transact independent cells in grid order. */
final class HearthProduction {
    private record Entry(String id,JsonObject row,CraftingEngine.Recipe recipe) {
        boolean bookOnly(){return row.has("requires_book_selection")&&row.get("requires_book_selection").getAsBoolean();}
        boolean automatic(){return row.has("auto_process")&&row.get("auto_process").getAsBoolean();}
        boolean single(){
            return recipe.materialOptions().size()==1&&recipe.materials().size()==1
                &&recipe.materials().getFirst().count()==1&&!id.equals(RecipeCatalog.HEARTH_EMBER);
        }
        boolean matches(FacilityBlockEntity be){
            return (!bookOnly()||be.batch>0&&be.selected.equals(id))&&RecipeLayout.forGrid(row,recipe,be)!=null;
        }
    }

    // A resource reload publishes a new immutable catalog. Never share the two eras' indexes.
    private static final class Index {
        final Map<String,JsonObject> catalog;
        final Map<String,List<Entry>> patterns=new HashMap<>(),singles=new HashMap<>();
        Index(Map<String,JsonObject> catalog){
            this.catalog=catalog;
            catalog.entrySet().stream().filter(e->{
                String station=e.getValue().get("station").getAsString();
                return station.equals("hearth")||station.equals("large_hearth");
            }).map(e->new Entry(e.getKey(),e.getValue(),RecipeCatalog.resolve(e.getKey(),e.getValue(),true)))
            .sorted(Comparator.comparing((Entry e)->!e.automatic()).thenComparing(e->e.row.has("native_recipe")).thenComparing(Entry::id))
            .forEach(entry->{
                var target=entry.single()?singles:patterns;
                var keys=new HashSet<String>();
                for(var option:entry.recipe.materialOptions())for(var ingredient:option)keys.addAll(ingredient.items());
                for(String key:keys)target.computeIfAbsent(key,ignored->new ArrayList<>()).add(entry);
            });
        }
    }
    private static volatile Index ancient,primitive;
    private static Index index(ServerLevel level){
        var catalog=RecipeCatalog.forLevel(level);
        boolean full=catalog==RecipeCatalog.all();
        var cached=full?ancient:primitive;
        if(cached==null||cached.catalog!=catalog){
            cached=new Index(catalog);
            if(full)ancient=cached;else primitive=cached;
        }
        return cached;
    }

    private final int[] ticks=new int[9],duration=new int[9];
    private final String[] recipes=new String[9],materials=new String[9];
    private boolean parallel,legacy;
    int elapsed(int i){return ticks[i];}
    int gauge(int i){return !parallel?-1:duration[i]==0?0:Math.min(16,ticks[i]*16/duration[i]);}

    void save(ValueOutput out){
        out.putBoolean("Parallel",parallel);
        if(legacy)out.putBoolean("LegacyHeat",true);
        for(int i=0;i<9;i++)if(ticks[i]>0){
            out.putInt("Heat"+i,ticks[i]);
            out.putString("HeatRecipe"+i,recipes[i]);
            out.putString("HeatItem"+i,materials[i]);
        }
    }
    void load(ValueInput in){
        parallel=in.getBooleanOr("Parallel",false);
        legacy=in.getIntOr("InventoryVersion",0)<3||in.getBooleanOr("LegacyHeat",false);
        for(int i=0;i<9;i++){
            ticks[i]=Math.clamp(in.getIntOr("Heat"+i,0),0,30000);
            recipes[i]=in.getStringOr("HeatRecipe"+i,"");
            materials[i]=in.getStringOr("HeatItem"+i,"");
        }
    }
    void bookSelection(){
        legacy=false;
    }
    private static String key(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    private static Entry pattern(FacilityBlockEntity be,List<Entry> choices){
        // Check only the materials here. A missing hammer, lesson, heat or free output must not
        // make a matching pattern fall through to a cheaper single-cell operation.
        Entry first=null;
        for(var entry:choices)if(entry.matches(be)){
            if(entry.id.equals(be.selected))return entry;
            if(first==null)first=entry;
        }
        return first;
    }
    private boolean shared(FacilityBlockEntity be,String id){
        if(parallel||!be.selected.equals(id))be.progress=0;
        if(!be.selected.equals(id))be.batch=0;
        Arrays.fill(ticks,0);
        parallel=false;
        legacy=false;
        be.selected=id;
        return false;
    }

    boolean process(FacilityBlockEntity be,ServerLevel world,boolean hot,int speed,boolean watching){
        String tutorial=TutorialRooms.smithRecipe(world,be.getBlockPos());
        if(legacy&&!tutorial.isEmpty())dev.primitivesurvival.tutorial.TutorialHearthRepair.removeOldBlooms(be);
        int first=0;
        while(first<9&&be.getItem(first).isEmpty())first++;
        if(first==9){
            be.progress=0;
            be.batch=0;
            Arrays.fill(ticks,0);
            parallel=legacy=false;
            return true;
        }
        var index=index(world);
        var match=pattern(be,index.patterns.getOrDefault(key(be.getItem(first)),List.of()));
        if(match!=null)return shared(be,match.id);
        if(!tutorial.isEmpty()&&!tutorial.equals("primitive_survival:refine_bloom"))return shared(be,tutorial);

        var operator=be.crafter();
        var active=new Entry[9];
        int primary=-1;
        for(int slot=0;slot<9;slot++){
            var stack=be.getItem(slot);
            if(stack.isEmpty())continue;
            for(var entry:index.singles.getOrDefault(key(stack),List.of())){
                boolean selected=be.selected.equals(entry.id);
                if(entry.bookOnly()&&(!selected||be.batch==0||slot!=4))continue;
                if(!tutorial.isEmpty()&&!tutorial.equals(entry.id))continue;
                if(!RecipeKnowledge.permits(operator,entry.id)||!RecipeInputs.validMaterial(entry.row,stack))continue;
                if(entry.row.has("distillation")){
                    if(entry.matches(be))return shared(be,entry.id);
                    continue;
                }
                if(!entry.automatic()&&!entry.recipe.alternatives().getFirst().isEmpty()&&!entry.matches(be))continue;
                if(active[slot]==null||selected)active[slot]=entry;
                if(selected)break;
            }
            if(active[slot]!=null&&(primary<0||slot==4))primary=slot;
        }
        int previous=legacy?be.progress:0;
        legacy=false;
        parallel=true;
        for(int i=0;i<9;i++){
            var entry=active[i];
            if(entry==null){ticks[i]=duration[i]=0;continue;}
            String material=key(be.getItem(i));
            duration[i]=entry.row.has("duration")?Math.max(1,entry.row.get("duration").getAsInt()):200;
            if(!entry.id.equals(recipes[i])||!material.equals(materials[i]))ticks[i]=0;
            recipes[i]=entry.id;
            materials[i]=material;
            // Old saves have just one timer. Assign it to one matching input exactly once.
            if(previous>0&&be.selected.equals(entry.id)){
                ticks[i]=Math.min(previous,duration[i]-1);
                previous=0;
            }
            if(!watching && FacilityBlockEntity.requiresViewer(entry.row))continue;
            if(!hot||RecipeLessons.required(entry.id)==RecipeLessons.NETHERITE&&!be.blazeHeat()){
                ticks[i]=Math.max(0,ticks[i]-2);
                continue;
            }
            advance(be,world,entry,i,speed);
        }
        if(primary<0){be.batch=be.progress=0;return true;}
        if(!be.selected.equals(recipes[primary]))be.batch=0;
        be.selected=recipes[primary];
        be.progress=ticks[primary];
        return true;
    }

    private void advance(FacilityBlockEntity be,ServerLevel world,Entry e,int slot,int speed){
        var input=be.getItem(slot);
        int output=FacilityBlockEntity.outputSlot(slot);
        var result=be.getItem(output);
        var recipe=e.recipe;
        // The isolated grid also scopes the components of bread, stew and inscribed tablets.
        var grid=new SimpleContainer(9);
        grid.setItem(4,input.copyWithCount(1));
        if(!dev.primitivesurvival.brewing.BrewingItems.validInputs(e.row,grid)
            ||!dev.primitivesurvival.food.BreadRecipes.validInputs(e.row,grid)
            ||!dev.primitivesurvival.food.StewRecipes.validInputs(e.row,grid))return;
        if(!result.isEmpty()){
            var product=RecipeCatalog.output(e.row,grid);
            if(!ItemStack.isSameItemSameComponents(result,product)||result.getCount()+product.getCount()>result.getMaxStackSize())return;
        }
        // Plain heating only needs a full inventory snapshot at completion.
        if(recipe.alternatives().getFirst().isEmpty()&&ticks[slot]+speed<duration[slot]){
            ticks[slot]+=speed;
            return;
        }
        var ingredient=new CraftingEngine.Ingredient(recipe.materials().getFirst().items(),1,Set.of(slot));
        var scoped=new CraftingEngine.Recipe(e.id,recipe.category(),List.of(ingredient),recipe.alternatives(),recipe.station(),recipe.result());
        var plan=be.evaluate(e.row,scoped,grid,output);
        if(plan==null||plan.crafted()!=1)return;
        if((ticks[slot]+=speed)<duration[slot])return;
        // Re-evaluate each cell against live tools so one breaking hammer cannot be spent twice.
        be.finish(world,scoped,e.row,grid,output,plan);
        ticks[slot]=0;
        if(be.selected.equals(e.id))be.batch=Math.max(0,be.batch-1);
    }
}
