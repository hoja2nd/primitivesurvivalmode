package dev.primitivesurvival.crafting;
import com.google.gson.*;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
/** Data determines placement/consumption for both book selection and manual input. */
public final class RecipeLayout {
    public record Cell(int slot,int ingredient,int count){}
    public static Set<Integer> separateMaterials(JsonObject data,List<CraftingEngine.Ingredient> ingredients){
        var separate=new HashSet<Integer>();if(!data.has("separate_material_cells"))return separate;
        if(!data.has("shapeless")||!data.get("shapeless").getAsBoolean())throw new IllegalArgumentException("Separate material cells require free placement");
        for(var value:data.getAsJsonArray("separate_material_cells")){int i=value.getAsInt();if(i<0||i>=ingredients.size()||!separate.add(i))throw new IllegalArgumentException("Invalid separate material index");}
        return separate;
    }
    public static List<Cell> cells(JsonObject data,int option,List<CraftingEngine.Ingredient> ingredients){
        if(!data.has("layouts")){
            int[] order={4,3,5,1,7,0,2,6,8};var fallback=new ArrayList<Cell>();
            if(ingredients.size()>9)throw new IllegalArgumentException("A 3x3 layout supports nine material types");
            for(int i=0;i<ingredients.size();i++)fallback.add(new Cell(order[i],i,ingredients.get(i).count()));return List.copyOf(fallback);
        }
        var options=data.getAsJsonArray("layouts");if(option>=options.size())throw new IllegalArgumentException("Missing alternate layout");
        var result=new ArrayList<Cell>();var used=new HashSet<Integer>();int[] amounts=new int[ingredients.size()];
        for(var entry:options.get(option).getAsJsonArray()){
            var v=entry.getAsJsonObject();var cell=new Cell(v.get("slot").getAsInt(),v.get("ingredient").getAsInt(),v.get("count").getAsInt());
            if(cell.slot<0||cell.slot>8||!used.add(cell.slot)||cell.ingredient<0||cell.ingredient>=ingredients.size()||cell.count<1)throw new IllegalArgumentException("Invalid recipe layout");
            amounts[cell.ingredient]+=cell.count;result.add(cell);
        }
        for(int i=0;i<amounts.length;i++)if(amounts[i]!=ingredients.get(i).count())throw new IllegalArgumentException("Layout amounts differ from ingredients");
        return List.copyOf(result);
    }
    record Preview(int option, int missing) {}
    static Preview preview(JsonObject row, CraftingEngine.Recipe recipe, List<ItemStack> supplies) {
        var stacks = supplies.stream().map(stack -> new CraftingEngine.Stack(
            BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), 0, 0,
            stack.getMaxStackSize(), Set.of(), false, false)).toList();
        int best = Integer.MAX_VALUE;
        int missing = 0, selectedOption = 0;
        for (int option = 0; option < recipe.materialOptions().size(); option++) {
            var ingredients = recipe.materialOptions().get(option);
            var cells = cells(row, option, ingredients);
            var requirements = new ArrayList<CraftingEngine.Ingredient>();
            for (var cell : cells) {
                var items = ingredients.get(cell.ingredient()).items();
                var sources = new HashSet<Integer>();
                for (int i = 0; i < stacks.size(); i++) {
                    if (items.contains(stacks.get(i).item()) && RecipeInputs.validInput(row, cell.slot(), supplies.get(i)))
                        sources.add(i);
                }
                requirements.add(new CraftingEngine.Ingredient(items, cell.count(), sources));
            }
            int[] filled = CraftingEngine.filledAmounts(stacks, requirements);
            int deficit = 0, mask = 0;
            for (int i = 0; i < cells.size(); i++) {
                var cell = cells.get(i);
                if (filled[i] < cell.count()) {
                    deficit += cell.count() - filled[i];
                    mask |= 1 << cell.slot();
                }
            }
            if (deficit < best) {
                best = deficit;
                missing = mask;
                selectedOption = option;
            }
        }
        return new Preview(selectedOption, missing);
    }

    public static List<ItemStack> place(JsonObject data,CraftingEngine.Recipe recipe,List<ItemStack> materials,int batch){
        for(int option=0;option<recipe.materialOptions().size();option++){
            var ingredients=recipe.materialOptions().get(option);var cells=cells(data,option,ingredients);
            var pool=materials.stream().map(ItemStack::copy).toList();var grid=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));boolean okay=true;
            for(var cell:cells){
                int wanted=RecipeCatalysts.amount(data,cell.ingredient,cell.count,batch);ItemStack assembled=ItemStack.EMPTY;
                for(var stack:pool){
                    if(stack.isEmpty()||!ingredients.get(cell.ingredient).items().contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))continue;
                    if(!RecipeInputs.validInput(data,cell.slot(),stack))continue;
                    if(!assembled.isEmpty()&&!ItemStack.isSameItemSameComponents(assembled,stack))continue;
                    if(wanted>stack.getMaxStackSize()){okay=false;break;}
                    int take=Math.min(wanted-assembled.getCount(),stack.getCount());
                    if(assembled.isEmpty())assembled=stack.split(take);else{assembled.grow(take);stack.shrink(take);}
                    if(assembled.getCount()==wanted)break;
                }
                if(assembled.getCount()!=wanted){okay=false;break;}grid.set(cell.slot,assembled);
            }
            if(okay&&pool.stream().allMatch(ItemStack::isEmpty))return grid;
        }
        if(data.has("separate_material_cells"))return null;
        // A free-position recipe can use different alternatives in separate physical cells.
        if(data.has("shapeless")&&data.get("shapeless").getAsBoolean()){
            var grid=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));
            int[] order={4,3,5,1,7,0,2,6,8};
            for(var material:materials){
                var remaining=material.copy();
                for(int slot:order){var target=grid.get(slot);if(!target.isEmpty()&&ItemStack.isSameItemSameComponents(target,remaining)){
                    int amount=Math.min(remaining.getCount(),target.getMaxStackSize()-target.getCount());target.grow(amount);remaining.shrink(amount);
                }}
                for(int slot:order)if(!remaining.isEmpty()&&grid.get(slot).isEmpty())grid.set(slot,remaining.split(Math.min(remaining.getCount(),remaining.getMaxStackSize())));
                if(!remaining.isEmpty())return null;
            }
            if(forGrid(data,recipe,new net.minecraft.world.SimpleContainer(grid.toArray(ItemStack[]::new)))!=null)return grid;
        }
        return null;
    }
    public static CraftingEngine.Recipe forGrid(JsonObject data,CraftingEngine.Recipe recipe,Container grid){
        if(dev.primitivesurvival.equipment.BraceletGems.operation(data))return dev.primitivesurvival.equipment.BraceletGems.forGrid(grid,recipe);
        if(dev.primitivesurvival.painting.PaintRecipes.operation(data))return dev.primitivesurvival.painting.PaintRecipes.forGrid(data,recipe,grid);
        if(dev.primitivesurvival.food.BreadRecipes.mix(data))return dev.primitivesurvival.food.BreadRecipes.forGrid(recipe,grid);
        if(!dev.primitivesurvival.food.BreadRecipes.validInputs(data,grid))return null;
        if(dev.primitivesurvival.food.StewRecipes.mix(data))return dev.primitivesurvival.food.StewRecipes.forGrid(recipe,grid);
        if(!dev.primitivesurvival.food.StewRecipes.validInputs(data,grid))return null;
        if(data.has("shapeless")&&data.get("shapeless").getAsBoolean()){
            for(int option=0;option<recipe.materialOptions().size();option++){
                var ingredients=recipe.materialOptions().get(option);var cells=cells(data,option,ingredients);
                var positioned=new ArrayList<CraftingEngine.Ingredient>();
                for(int i=0;i<ingredients.size();i++){
                    var ingredient=ingredients.get(i);var slots=new HashSet<Integer>();
                    for(int slot=0;slot<9;slot++){
                        var stack=grid.getItem(slot);if(stack.isEmpty()||!ingredient.items().contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))continue;
                        boolean valid=true;
                        for(var cell:cells)if(cell.ingredient==i&&!RecipeInputs.validInput(data,cell.slot,stack)){valid=false;break;}
                        if(valid)slots.add(slot);
                    }
                    positioned.add(new CraftingEngine.Ingredient(ingredient.items(),ingredient.count(),Set.copyOf(slots)));
                    if(slots.isEmpty()){positioned.clear();break;}
                }
                if(!positioned.isEmpty()){var matched=matchShapeless(positioned,grid,separateMaterials(data,ingredients));if(matched!=null)return new CraftingEngine.Recipe(recipe.id(),recipe.category(),matched,recipe.alternatives(),recipe.station(),recipe.result());}
            }
            return null;
        }
        if(!dev.primitivesurvival.brewing.BrewingItems.validInputs(data,grid))return null;
        for(int option=0;option<recipe.materialOptions().size();option++){
            var ingredients=recipe.materialOptions().get(option);var cells=cells(data,option,ingredients);
            // Single-log plank recipes may be placed in any one cell, like vanilla planks.
            // Multi-cell patterns retain their specified positions unless the data opts in.
            boolean translate=data.has("allow_translation") && data.get("allow_translation").getAsBoolean();
            for(int mirror=0;mirror<(data.has("mirror")&&data.get("mirror").getAsBoolean()?2:1);mirror++)for(int dy=translate?-2:0;dy<=(translate?2:0);dy++)for(int dx=translate?-2:0;dx<=(translate?2:0);dx++){
                var used=new HashSet<Integer>();var positioned=new ArrayList<CraftingEngine.Ingredient>();boolean okay=true;
                for(var cell:cells){var ingredient=ingredients.get(cell.ingredient);
                    int x=(mirror==0?cell.slot%3:2-cell.slot%3)+dx,y=cell.slot/3+dy;
                    if(x<0||x>2||y<0||y>2){okay=false;break;}
                    int slot=y*3+x;var item=grid.getItem(slot);
                    if(item.getCount()<cell.count||!ingredient.items().contains(BuiltInRegistries.ITEM.getKey(item.getItem()).toString())){okay=false;break;}
                    if (data.has("paint_slots") && !dev.primitivesurvival.painting.PaintRecipes.validInput(data, cell.slot, item)) {okay=false;break;}
                    used.add(slot);positioned.add(new CraftingEngine.Ingredient(ingredient.items(),cell.count,Set.of(slot)));
                }
                for(int i=0;i<9;i++)if(!used.contains(i)&&!grid.getItem(i).isEmpty())okay=false;
                if(okay)return new CraftingEngine.Recipe(recipe.id(),recipe.category(),positioned,recipe.alternatives(),recipe.station(),recipe.result());
            }
        }
        return null;
    }

    /** Cover every occupied cell, then fulfill totals; overlapping tags/components cannot reuse a unit. */
    private static List<CraftingEngine.Ingredient> matchShapeless(List<CraftingEngine.Ingredient> ingredients,Container grid,Set<Integer> separate){
        int sink=10+ingredients.size(),occupied=0,required=0;int[][] capacity=new int[sink+1][sink+1];
        for(int slot=0;slot<9;slot++)if(!grid.getItem(slot).isEmpty()){capacity[0][slot+1]=1;occupied++;}
        for(int i=0;i<ingredients.size();i++){
            var ingredient=ingredients.get(i);capacity[10+i][sink]=ingredient.count();required+=ingredient.count();
            for(int slot:ingredient.slots())capacity[slot+1][10+i]=separate.contains(i)?1:grid.getItem(slot).getCount();
        }
        if(occupied==0||occupied>required)return null;
        int total=0;
        for(int phase=0;phase<2;phase++){
            if(phase==1)for(int slot=0;slot<9;slot++)if(!grid.getItem(slot).isEmpty())capacity[0][slot+1]+=grid.getItem(slot).getCount()-1;
            int target=phase==0?occupied:required;
            while(total<target){
                int[] parent=new int[sink+1];Arrays.fill(parent,-1);parent[0]=0;
                var queue=new ArrayDeque<Integer>();queue.add(0);
                while(!queue.isEmpty()&&parent[sink]<0){
                    int node=queue.remove();
                    for(int next=1;next<=sink;next++)if(parent[next]<0&&capacity[node][next]>0){parent[next]=node;queue.add(next);}
                }
                if(parent[sink]<0)return null;
                int amount=target-total;
                for(int node=sink;node!=0;node=parent[node])amount=Math.min(amount,capacity[parent[node]][node]);
                for(int node=sink;node!=0;node=parent[node]){capacity[parent[node]][node]-=amount;capacity[node][parent[node]]+=amount;}
                total+=amount;
            }
        }
        var matched=new ArrayList<CraftingEngine.Ingredient>();
        for(int i=0;i<ingredients.size();i++){var ingredient=ingredients.get(i);if(!separate.contains(i))matched.add(ingredient);else for(int slot:ingredient.slots())if(capacity[10+i][slot+1]>0)matched.add(new CraftingEngine.Ingredient(ingredient.items(),1,Set.of(slot)));}
        return matched;
    }
}
