package dev.primitivesurvival.metallurgy;

import com.google.gson.JsonObject;
import java.util.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import dev.primitivesurvival.furnace.PrimitiveFurnaces;
import dev.primitivesurvival.furnace.NetherHeat;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** Heat and materials stay local. Forging validates and wears the nearby crafter's own tools. */
public final class FacilityBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SIZE = 22, OUTPUT = 9, EMBER = 10, FUEL = 11, BELLOWS = 20, TOOL = 21;
    // The old 22-slot prefix is also the virtual inventory used by the crafting engine.
    public static final int LARGE_SIZE=SIZE+8;
    public static int outputSlot(int input){
        if(input<0||input>=9)throw new IndexOutOfBoundsException(input);
        return input==4?OUTPUT:SIZE+input-(input>4?1:0);
    }
    private NonNullList<ItemStack> items;
    private final HearthProduction production;
    public int cellProgress(int input){return production==null?0:production.elapsed(input);}
    void selectBookRecipe(String id,int amount){
        if(!selected.equals(id))progress=0;
        if(production!=null)production.bookSelection();
        selected=id;
        batch=amount;
    }
    public String selected = "";
    public int batch, burn, totalBurn, progress;
    private int pendingAsh;
    private boolean burningAsh;
    // The consumed unit owns the heat until expiry, even if the fuel grid changes.
    private boolean blazeHeat;
    public DistillerBlockEntity distiller(){return large()&&level!=null&&level.getBlockEntity(worldPosition.above()) instanceof DistillerBlockEntity be?be:null;}
    private boolean distillation(com.google.gson.JsonObject row){return row!=null&&row.has("distillation");}
    /** The book, selection and processing use the same live retort slots. */
    public String apparatusProblem(JsonObject row) {
        if (!distillation(row)) return "";
        var retort = distiller();
        if (retort == null) return "distiller_required";
        if (row.get("distillation").getAsString().equals("mercury")
            && !retort.getItem(DistillerBlockEntity.BOTTLE).is(Items.GLASS_BOTTLE)) return "distiller_bottle_required";
        var output = retort.getItem(DistillerBlockEntity.OUTPUT);
        if (!output.isEmpty()) {
            var result = row.getAsJsonObject("result");
            var expected = RecipeCatalog.item(result.get("item").getAsString()).getDefaultInstance();
            if (!ItemStack.isSameItemSameComponents(output, expected)
                || output.getCount() + result.get("count").getAsInt() > output.getMaxStackSize())
                return "distiller_output_full";
        }
        return "";
    }
    public boolean apparatusReady(JsonObject row) { return apparatusProblem(row).isEmpty(); }
    public int pendingAsh(){return pendingAsh;}
    private void collectAsh(ServerLevel world){
        if(pendingAsh==0)return;
        int slot=-1;
        for(int i=10;i<fuelEnd();i++)if(getItem(i).is(Minerals.ASH)){slot=i;break;}
        if(slot<0)for(int i=10;i<fuelEnd();i++)if(getItem(i).isEmpty()){slot=i;break;}
        if(slot>=0){
            var stack=getItem(slot);int fit=Math.min(pendingAsh,64-stack.getCount());
            if(fit>0){if(stack.isEmpty())setItem(slot,new ItemStack(Minerals.ASH,fit));else stack.grow(fit);pendingAsh-=fit;}
        }
        // Keep one ash pile in the fuel grid. Overflow is a real server-side item, never a fuel stall.
        while(pendingAsh>0){
            int count=Math.min(64,pendingAsh);
            var ash=new net.minecraft.world.entity.item.ItemEntity(world,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()-.2,new ItemStack(Minerals.ASH,count));
            ash.setDeltaMovement(0,.1,-.1);ash.setDefaultPickUpDelay();world.addFreshEntity(ash);pendingAsh-=count;
        }
    }
    private final Set<String> usedRecipes=new HashSet<>();
    private float experience;
    private final Set<net.minecraft.server.level.ServerPlayer> viewers = Collections.newSetFromMap(new WeakHashMap<>());
    void watch(net.minecraft.server.level.ServerPlayer player) { viewers.add(player); }

    // A saved crafter can supply tools for ordinary heating. Only a live menu authorizes forging.
    boolean hasViewer() {
        viewers.removeIf(p -> p.isRemoved() || p.isSpectator() || p.level() != level
            || !(p.containerMenu instanceof FacilityMenu menu) || menu.facility != this || !menu.stillValid(p));
        if (viewers.isEmpty()) return false;
        if (!viewers.contains(crafter())) bind(viewers.iterator().next());
        return true;
    }

    int heatingSpeed(boolean watching) {
        return watching && large() && ToolFunctions.of(getItem(BELLOWS)).contains("bellows") ? 2 : 1;
    }

    static boolean requiresViewer(JsonObject row) {
        return row != null && row.has("completion_sound")
            && row.get("completion_sound").getAsString().startsWith("minecraft:block.anvil.");
    }

    private UUID crafter;
    private java.lang.ref.WeakReference<net.minecraft.server.level.ServerPlayer> activeCrafter=new java.lang.ref.WeakReference<>(null);
    public void bind(net.minecraft.server.level.ServerPlayer player){crafter=player.getUUID();activeCrafter=new java.lang.ref.WeakReference<>(player);setChanged();}
    public net.minecraft.server.level.ServerPlayer crafter(){
        if(!(level instanceof ServerLevel world)||crafter==null)return null;
        var player=activeCrafter.get();if(player==null||player.isRemoved()||!player.getUUID().equals(crafter)){var found=world.getPlayerByUUID(crafter);player=found instanceof net.minecraft.server.level.ServerPlayer p?p:null;}
        return player!=null&&!player.isRemoved()&&player.isAlive()&&!player.isSpectator()&&player.level()==world&&player.distanceToSqr(Vec3.atCenterOf(worldPosition))<=64?player:null;
    }
    private ItemStack ownedStack(net.minecraft.server.level.ServerPlayer player,int index){
        if(index<58)return player.getInventory().getItem(index-22);
        if(index<112)return dev.primitivesurvival.storage.MaterialPouch.get(player).getItem(index-58);
        return index==112?player.getOffhandItem():ItemStack.EMPTY;
    }
    private void ownedStack(net.minecraft.server.level.ServerPlayer player,int index,ItemStack stack){
        if(index<58)player.getInventory().setItem(index-22,stack);
        else if(index<112)dev.primitivesurvival.storage.MaterialPouch.get(player).setItem(index-58,stack);
        else if(index==112)player.setItemInHand(InteractionHand.OFF_HAND,stack);
        // The retired separate-shield cell113 has no owner.
    }
    public void award(net.minecraft.server.level.ServerPlayer player) {
        player.awardRecipesByKey(usedRecipes.stream().map(id->net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,net.minecraft.resources.Identifier.parse(id))).toList());
        int points=(int)experience;if(player.getRandom().nextFloat()<experience-points)points++;
        if(points>0)net.minecraft.world.entity.ExperienceOrb.award(player.level(),player.position(),points);
        experience=0;usedRecipes.clear();setChanged();
    }
    public void restoreNativeAwards(net.minecraft.nbt.CompoundTag saved,ServerLevel world) {
        var previous=saved.getCompoundOrEmpty("RecipesUsed");
        for(String id:previous.keySet())world.recipeAccess().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,net.minecraft.resources.Identifier.parse(id))).ifPresent(holder->{
            if(holder.value() instanceof net.minecraft.world.item.crafting.AbstractCookingRecipe recipe){usedRecipes.add(id);experience+=recipe.experience()*previous.getIntOr(id,0);}
        });
    }
    public final ContainerData data = new ContainerData() {
        public int get(int i) {
            if(i>=12)return production==null?0:production.gauge(i-12);
            var pot=dev.primitivesurvival.brewing.PotBrews.displayed(FacilityBlockEntity.this);var b=dev.primitivesurvival.brewing.PotBrews.content(pot);
            return switch(i) { case 0 -> station(); case 1 -> burn; case 2 -> progress; case 3 -> duration(); case 4 -> batch;
                case 5 -> !large()&&!pot.isEmpty()?1:0;case 6 -> b.mash();case 7 -> level==null?b.ferment():dev.primitivesurvival.brewing.PotBrews.elapsed(pot,level);case 8 -> b.mashTotal();case 9 -> b.fermentTotal();
                case 10 -> dev.primitivesurvival.brewing.PotBrews.alcohol(pot)||b.stage().equals("vinegar")?1:0;
                case 11 -> (int)(48L*(level==null?b.vinegar():dev.primitivesurvival.brewing.PotBrews.vinegarElapsed(pot,level))/dev.primitivesurvival.brewing.PotBrews.vinegarTicks(b));default -> 0; };
        }
        public void set(int i,int v) { switch(i) { case 1 -> burn=v; case 2 -> progress=v; case 4 -> batch=v; } }
        public int getCount() { return 21; }
    };
    public FacilityBlockEntity(BlockPos pos,BlockState state) {
        super(Facilities.TYPE,pos,state);
        production=large()?new HearthProduction():null;
        items=NonNullList.withSize(large()?LARGE_SIZE:SIZE,ItemStack.EMPTY);
    }
    public int station() { int value=((Facilities.FacilityBlock)getBlockState().getBlock()).station; return value < Facilities.SMALL ? Facilities.LARGE : value; }
    public boolean large() { return station()==Facilities.LARGE; }
    public Set<Integer> materials() { return large()?Set.of(0,1,2,3,4,5,6,7,8):Set.of(4); }
    /** A single-cell hearth accepts the entire material stack in its only input. */
    public com.google.gson.JsonObject layout(com.google.gson.JsonObject row) {
        if (row == null || large() || !row.has("single_slot_hearth") || !row.get("single_slot_hearth").getAsBoolean()) return row;
        var copy = row.deepCopy();
        copy.remove("layouts");
        return copy;
    }
    public int fuelEnd() { return large()?20:15; }
    public int emberSlot() { for(int i=10;i<fuelEnd();i++) if(Embers.is(getItem(i))) return i; return -1; }
    @Override public int[] getSlotsForFace(Direction direction) {
        if(direction==Direction.DOWN) {
            return java.util.stream.IntStream.concat(large()?java.util.stream.IntStream.range(0,9).map(FacilityBlockEntity::outputSlot):java.util.stream.IntStream.of(OUTPUT), materials().stream().sorted()
                .filter(slot -> getItem(slot).is(ModItems.FIRED_BOWL)).mapToInt(Integer::intValue)).toArray();
        }
        return direction==Direction.UP?materials().stream().sorted().mapToInt(Integer::intValue).toArray():java.util.stream.IntStream.range(10,fuelEnd()).toArray();
    }
    @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,Direction direction) { return canPlaceItem(slot,stack); }
    @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,Direction direction) { return !(burn>0&&Embers.is(stack)); }
    public boolean supports(com.google.gson.JsonObject row) { String name=row.get("station").getAsString(); return name.equals("hearth") || large() && name.equals("large_hearth") || !large()&&name.equals("small_hearth"); }
    public String stationName() { return Facilities.STATIONS[station()]; }
    public int duration() { var row = RecipeCatalog.forLevel(level).get(selected); return row != null && row.has("duration") ? Math.max(1,row.get("duration").getAsInt()) : 200; }
    @Override protected Component getDefaultName() { return Component.translatable("block.primitive_survival." + stationName()); }
    @Override public int getContainerSize() { return items.size(); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> value) { items=value; }
    @Override protected AbstractContainerMenu createMenu(int id,Inventory inventory) {
        if(inventory.player instanceof net.minecraft.server.level.ServerPlayer player){
            bind(player);var legacy=getItem(TOOL);player.getInventory().add(legacy);dev.primitivesurvival.storage.MaterialPouch.insert(dev.primitivesurvival.storage.MaterialPouch.get(player),legacy);
        }
        return new FacilityMenu(id,inventory,this);
    }
    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out); ContainerHelper.saveAllItems(out,items);
        out.putInt("InventoryVersion",production==null?2:3);
        if(production!=null)production.save(out);
        out.putString("Recipe",selected); out.putInt("Batch",batch); out.putInt("Burn",burn); out.putInt("TotalBurn",totalBurn); out.putInt("Progress",progress);
        out.putInt("PendingAsh",pendingAsh);out.putBoolean("BurningAsh",burningAsh);
        out.putBoolean("BlazeHeat",blazeHeat);
        out.putFloat("Experience",experience);out.store("UsedRecipes",com.mojang.serialization.Codec.STRING.listOf(),List.copyOf(usedRecipes));
        if(crafter!=null)out.putString("Crafter",crafter.toString());
    }
    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in); items=NonNullList.withSize(large()?LARGE_SIZE:SIZE,ItemStack.EMPTY); ContainerHelper.loadAllItems(in,items);
        if(in.getIntOr("InventoryVersion",0)<2) { items.set(TOOL,items.get(12));items.set(12,ItemStack.EMPTY); }
        selected=in.getStringOr("Recipe",""); batch=Math.max(0,Math.min(64,in.getIntOr("Batch",0)));
        burn=Math.max(0,in.getIntOr("Burn",0)); totalBurn=Math.max(0,in.getIntOr("TotalBurn",0)); progress=Math.max(0,in.getIntOr("Progress",0));
        if(production!=null)production.load(in);
        pendingAsh=Math.max(0,in.getIntOr("PendingAsh",0));burningAsh=in.getBooleanOr("BurningAsh",false);
        blazeHeat=burn>0 && in.getBooleanOr("BlazeHeat",false);
        experience=Math.max(0,in.getFloatOr("Experience",0));usedRecipes.clear();usedRecipes.addAll(in.read("UsedRecipes",com.mojang.serialization.Codec.STRING.listOf()).orElse(List.of()));
        try{crafter=UUID.fromString(in.getStringOr("Crafter",""));}catch(IllegalArgumentException ignored){crafter=null;}
    }
    public static boolean acceptsFuel(Level level, boolean large, ItemStack stack) {
        if (stack.is(Items.BLAZE_POWDER))
            return large && level!=null && !dev.primitivesurvival.difficulty.EraContent.denied(level,stack);
        return PrimitiveFurnaces.acceptsFuel(level,stack);
    }
    public boolean fuel(ItemStack stack) { return !Embers.is(stack) && acceptsFuel(getLevel(),large(),stack); }
    @Override public boolean canPlaceItem(int slot,ItemStack stack) {
        if(materials().contains(slot)) return !Embers.is(stack);
        if(slot>=10 && slot<fuelEnd()) return Embers.is(stack) ? emberSlot()<0 : fuel(stack);
        if(slot==BELLOWS) return large() && ToolFunctions.of(stack).contains("bellows");
        return false;
    }
    public boolean fireStarting(){return selected.equals(RecipeCatalog.HEARTH_EMBER);}
    private static boolean requiresBookSelection(JsonObject row) {
        return row != null && row.has("requires_book_selection") && row.get("requires_book_selection").getAsBoolean();
    }
    private static boolean autoProcess(JsonObject row) {
        return row.has("auto_process") && row.get("auto_process").getAsBoolean();
    }
    /** Pick an ordinary cooking recipe for manually inserted material. */
    private void manualRecipe() {
        if(fireStarting()&&batch>0&&plan()!=null)return;
        if(level instanceof ServerLevel world){var tutorial=dev.primitivesurvival.tutorial.TutorialRooms.smithRecipe(world,worldPosition);if(!tutorial.isEmpty()){if(!selected.equals(tutorial)){selected=tutorial;progress=0;}return;}}
        var row=RecipeCatalog.forLevel(level).get(selected);
        if(requiresBookSelection(row)) {
            if(plan()!=null)return;
            selected="";
            batch=0;
            progress=0;
            row=null;
        }
        if(materials().stream().allMatch(i->getItem(i).isEmpty()))return;
        // An exact multi-cell layout takes precedence over loose-ingot processing.
        boolean multipleCells = large() && materials().stream().filter(i -> !getItem(i).isEmpty()).limit(2).count() == 2;
        if (requiresViewer(row) && RecipeLayout.forGrid(layout(row), RecipeCatalog.resolve(selected,row,true), this) != null) return;
        boolean hasPlan = row != null && supports(row) && plan() != null;
        if (hasPlan && (!multipleCells || batch > 0 || !autoProcess(row) || !getItem(OUTPUT).isEmpty())) return;
        String fallback = hasPlan ? selected : "";
        var operator=crafter();
        for(var entry:RecipeCatalog.forLevel(level).entrySet().stream().sorted(Comparator.<Map.Entry<String,com.google.gson.JsonObject>,Boolean>comparing(e->!autoProcess(e.getValue())).thenComparing(e->e.getValue().has("native_recipe")).thenComparing(Map.Entry::getKey)).toList()) {
            var candidate=entry.getValue();
            if(!RecipeKnowledge.permits(operator,entry.getKey())||!supports(candidate)||requiresBookSelection(candidate))continue;
            var recipe=RecipeCatalog.resolve(entry.getKey(),candidate,true);
            if(autoProcess(candidate)){
                var ingredient=recipe.materials().getFirst();
                if(materials().stream().anyMatch(i->!getItem(i).isEmpty()&&!ingredient.items().contains(BuiltInRegistries.ITEM.getKey(getItem(i).getItem()).toString())))continue;
                var input=snapshot(recipe);var tools=java.util.stream.IntStream.range(22,input.size()).boxed().collect(java.util.stream.Collectors.toSet());
                if(!new CraftingEngine().hasTools(input,recipe,tools))continue;
            }
            if((large() || candidate.has("single_slot_hearth")) && RecipeLayout.forGrid(layout(candidate),recipe,this)!=null) {
                if(!selected.equals(entry.getKey()))progress=0;selected=entry.getKey();return;
            }
            if (!fallback.isEmpty() || recipe.materials().size() != 1 || recipe.materials().getFirst().count() != 1
                || (!recipe.alternatives().getFirst().isEmpty() && !autoProcess(candidate))) continue;
            for (int slot : materials()) {
                if (recipe.materials().getFirst().items().contains(BuiltInRegistries.ITEM.getKey(getItem(slot).getItem()).toString())) {
                    fallback = entry.getKey();
                    break;
                }
            }
            if (!multipleCells && !fallback.isEmpty()) break;
        }
        if (!fallback.isEmpty() && !selected.equals(fallback)) {
            selected = fallback;
            progress = 0;
        }
    }
    public List<CraftingEngine.Stack> snapshot(CraftingEngine.Recipe recipe) {
        return snapshot(recipe,this,OUTPUT);
    }
    private List<CraftingEngine.Stack> snapshot(CraftingEngine.Recipe recipe,Container grid,int outputSlot) {
        var outputRow=RecipeCatalog.forLevel(level).get(recipe.id());
        var output=(dev.primitivesurvival.food.BreadRecipes.bake(outputRow)||dev.primitivesurvival.food.StewRecipes.operation(outputRow,"stew_cook")||dev.primitivesurvival.records.ClayTablets.firing(outputRow))?RecipeCatalog.output(outputRow,grid):RecipeCatalog.item(recipe.result().item()).getDefaultInstance();
        var stacks=new ArrayList<ItemStack>(items.subList(0,SIZE));
        stacks.set(OUTPUT,getItem(outputSlot));
        if(distillation(RecipeCatalog.forLevel(level).get(recipe.id())))stacks.set(OUTPUT,distiller()==null?ItemStack.EMPTY:distiller().getItem(DistillerBlockEntity.OUTPUT));
        var player=crafter();if(player!=null)for(int i=22;i<114;i++)stacks.add(ownedStack(player,i));
        return stacks.stream().map(s -> new CraftingEngine.Stack(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),ToolWear.damage(s),ToolWear.maximum(s),
            s.getMaxStackSize(),ToolFunctions.of(s),ToolFunctions.fragile(s),ItemStack.isSameItemSameComponents(s,output))).toList();
    }
    public CraftingEngine.Result plan() {
        var row=RecipeCatalog.forLevel(level).get(selected);
        if(row == null || !RecipeKnowledge.permits(crafter(),selected) || requiresBookSelection(row)&&batch==0 || !supports(row)||!apparatusReady(row)||!dev.primitivesurvival.brewing.BrewingItems.validInputs(row,this)||!dev.primitivesurvival.food.StewRecipes.validInputs(row,this)||!dev.primitivesurvival.food.BreadRecipes.validInputs(row,this)) return null;
        var recipe=RecipeCatalog.resolve(selected,row,true);
        if(row.getAsJsonArray("materials").size()==1 && recipe.materials().getFirst().count()==1 &&
            (recipe.alternatives().getFirst().isEmpty() || row.has("auto_process")&&row.get("auto_process").getAsBoolean())) {
            var ingredient=recipe.materials().getFirst();int match=-1;
            if(row.has("auto_process")&&row.get("auto_process").getAsBoolean() && materials().stream().anyMatch(i->!getItem(i).isEmpty()&&!ingredient.items().contains(BuiltInRegistries.ITEM.getKey(getItem(i).getItem()).toString())))return null;
            for(int i:materials()) if(ingredient.items().contains(BuiltInRegistries.ITEM.getKey(getItem(i).getItem()).toString()) && !getItem(i).isEmpty()&&dev.primitivesurvival.crafting.RecipeInputs.validMaterial(row,getItem(i))) { match=i;break; }
            if(match<0)return null;
            recipe=new CraftingEngine.Recipe(recipe.id(),recipe.category(),List.of(new CraftingEngine.Ingredient(ingredient.items(),1,Set.of(match))),recipe.alternatives(),recipe.station(),recipe.result());
        } else { recipe=RecipeLayout.forGrid(layout(row),recipe,this);if(recipe==null)return null; }
        return evaluate(row,recipe,this,OUTPUT);
    }
    CraftingEngine.Result evaluate(JsonObject row,CraftingEngine.Recipe recipe,Container grid,int outputSlot){
        var snapshot=snapshot(recipe,grid,outputSlot);var tools=new HashSet<Integer>();for(int i=22;i<snapshot.size();i++)tools.add(i);
        var result=new CraftingEngine().craft(snapshot,recipe,1,Map.of(),Set.of(stationName(),"hearth"),
            new CraftingEngine.Scope(materials(),tools,Set.of(OUTPUT)));
        return RecipeCatalysts.preserve(row,snapshot,result);
    }
    public static void tick(Level level,BlockPos pos,BlockState state,FacilityBlockEntity be) {
        if(!(level instanceof ServerLevel world)) return;
        int emberIndex=be.emberSlot();
        for(int i=0;i<be.getContainerSize();i++) if(i!=emberIndex) Embers.tick(be.getItem(i),world);
        boolean wasLit=be.burn>0; if(wasLit) be.burn--;
        if(wasLit&&be.burn==0&&be.burningAsh){be.pendingAsh++;be.burningAsh=false;}
        if(be.burn==0) be.blazeHeat=false;
        be.collectAsh(world);
        var ember=emberIndex<0?ItemStack.EMPTY:be.getItem(emberIndex);
        if(wasLit) Embers.maintain(ember); else Embers.tick(ember,world);

        boolean soul=false;
        if(Embers.is(ember) && be.burn==0 && world.dimension()==Level.NETHER) for(int i=10;i<be.fuelEnd();i++) {
            if(!PrimitiveFurnaces.netherFuel(world,be.getItem(i))) continue;
            soul=NetherHeat.soul(be.getItem(i));
            be.totalBurn=be.burn=1;
            be.burningAsh=false;
            break;
        }
        if(be.burn == 0 && Embers.is(ember)) {
            for(int i=10;i<be.fuelEnd();i++) {
                var fuel=be.getItem(i);if(PrimitiveFurnaces.netherMaterial(fuel)||!be.fuel(fuel))continue;
                be.blazeHeat=fuel.is(Items.BLAZE_POWDER);
                var source=be.blazeHeat ? Items.CHARCOAL.getDefaultInstance() : fuel;
                var component=source.get(net.minecraft.core.component.DataComponents.COOKING_FUEL);
                be.totalBurn=be.burn=Math.max(1,component.burnTime().get(be.getLootContext(world),0));
                // Liquids retain their native container; solid fuels leave one shared ash residue.
                be.burningAsh=!fuel.is(Items.LAVA_BUCKET);
                var remainder=fuel.getItem().getCraftingRemainder();fuel.shrink(1);
                if(remainder!=null){var left=remainder.create();if(fuel.isEmpty())be.setItem(i,left);else Block.popResource(world,pos,left);}
                break;
            }
        }
        boolean lit=be.burn>0;
        if(lit) Embers.maintain(ember); else if(wasLit) Embers.resume(ember,world);
        boolean potBrewing=dev.primitivesurvival.brewing.PotBrews.hearth(be,world,lit);
        boolean watching=be.hasViewer();
        int speed=be.heatingSpeed(watching);
        boolean parallel=be.large()&&be.production.process(be,world,lit&&!potBrewing,speed,watching);
        if(!parallel)be.sharedHeat(world,pos,lit,potBrewing,speed,watching);
        var fireState=NetherHeat.state(state,lit,soul);
        if(state!=fireState)world.setBlockAndUpdate(pos,fireState);
        be.setChanged();
    }

    private void sharedHeat(ServerLevel world,BlockPos pos,boolean lit,boolean potBrewing,int speed,boolean watching){
        if(!large())manualRecipe();
        if(!watching && requiresViewer(RecipeCatalog.forLevel(level).get(selected)))return;
        var plan=plan();
        boolean casting=RecipeLessons.required(selected)==RecipeLessons.NETHERITE;
        if(!potBrewing&&(!casting||large()&&blazeHeat)&&(lit||fireStarting())&&plan!=null&&plan.crafted()==1){
            if((progress+=speed)>=duration()){
                var row=RecipeCatalog.forLevel(level).get(selected);
                finish(world,RecipeCatalog.resolve(selected,row,true),row,this,OUTPUT,plan);
                batch=Math.max(0,batch-1);
                progress=0;
            }
        }else if(!large()||!lit)progress=Math.max(0,progress-2);
    }

    boolean blazeHeat(){return blazeHeat;}
    void finish(ServerLevel world,CraftingEngine.Recipe recipe,JsonObject row,Container grid,int outputSlot,CraftingEngine.Result plan){
        var pos=worldPosition;
        var before=snapshot(recipe,grid,outputSlot);
        var next=plan.inventory();
        var craftedOutput=(dev.primitivesurvival.food.BreadRecipes.bake(row)||dev.primitivesurvival.food.StewRecipes.operation(row,"stew_cook")||dev.primitivesurvival.records.ClayTablets.firing(row))?RecipeCatalog.output(row,grid):ItemStack.EMPTY;
        var retort=distillation(row)?distiller():null;
        for(int i : new int[]{0,1,2,3,4,5,6,7,8,OUTPUT}) {
            if(next.get(i).equals(before.get(i))) continue;
            var s=next.get(i);
            var old=i==OUTPUT&&retort!=null?retort.getItem(DistillerBlockEntity.OUTPUT):getItem(i==OUTPUT?outputSlot:i);
            var replacement=s.count()==0 ? ItemStack.EMPTY : old.is(RecipeCatalog.item(s.item())) ? old.copyWithCount(s.count()) : new ItemStack(RecipeCatalog.item(s.item()),s.count());
            if (i != OUTPUT && replacement.isEmpty() && old.is(ModItems.SUGAR_CANE_JUICE_BOWL)) replacement = new ItemStack(ModItems.FIRED_BOWL);
            if(i==OUTPUT&&!replacement.isEmpty()&&!craftedOutput.isEmpty())replacement=craftedOutput.copyWithCount(s.count());
            if(!replacement.isEmpty()) ToolWear.set(replacement,s.damage());
            if(i==OUTPUT&&retort!=null)retort.setItem(DistillerBlockEntity.OUTPUT,replacement);else setItem(i==OUTPUT?outputSlot:i,replacement);
        }
        if(retort!=null){if(row.get("distillation").getAsString().equals("mercury"))retort.removeItem(DistillerBlockEntity.BOTTLE,1);retort.setChanged();}
        var player=crafter();
        if(player!=null)for(int i=SIZE;i<next.size();i++)if(!next.get(i).equals(before.get(i))){
            var s=next.get(i);var old=ownedStack(player,i);int broken=ToolWear.leavesKindling(old)?Math.max(0,before.get(i).count()-s.count()):0;
            var replacement=s.count()==0?ItemStack.EMPTY:old.copyWithCount(s.count());
            if(!replacement.isEmpty()){ToolWear.set(replacement,s.damage());}
            if(replacement.isEmpty()&&broken>0){replacement=new ItemStack(ModItems.KINDLING,broken);broken=0;}
            ownedStack(player,i,replacement);
            if(broken>0){var fuel=new ItemStack(ModItems.KINDLING,broken);player.getInventory().add(fuel);if(!fuel.isEmpty())Block.popResource(world,pos,fuel);}
            player.getInventory().setChanged();
        }
        if(row.has("completion_sound"))BuiltInRegistries.SOUND_EVENT.getOptional(net.minecraft.resources.Identifier.parse(row.get("completion_sound").getAsString())).ifPresent(sound->world.playSound(null,pos,sound,net.minecraft.sounds.SoundSource.BLOCKS,1F,1F));
        if(row.has("native_recipe")){usedRecipes.add(row.get("native_recipe").getAsString());experience+=row.get("experience").getAsFloat();}
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){
        super.preRemoveSideEffects(pos,state);
        if(level!=null&&!level.isClientSide()&&pendingAsh>0){Block.popResource(level,pos,new ItemStack(Minerals.ASH,pendingAsh));pendingAsh=0;}
    }
}
