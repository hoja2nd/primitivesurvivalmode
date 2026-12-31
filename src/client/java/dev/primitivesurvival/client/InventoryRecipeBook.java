package dev.primitivesurvival.client;

import com.google.gson.*;
import java.util.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.crafting.RecipeBookPackets;
import dev.primitivesurvival.crafting.RecipeBookPresentation;
import dev.primitivesurvival.network.HandPayloads;
import dev.primitivesurvival.client.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.primitivesurvival.ModItems;

/** Recipe book inside the ordinary player inventory; never a separate crafting screen. */
public final class InventoryRecipeBook {
    private static final Map<AbstractContainerScreen<?>, InventoryRecipeBook> BOOKS = new WeakHashMap<>();
    private final AbstractContainerScreen<?> screen;
    private final Minecraft client = Minecraft.getInstance();
    private final List<Button> buttons = new ArrayList<>();
    private JsonArray recipes = new JsonArray();
    private String selected = "", status = "";
    private String ghostRecipe="",previewChoice="",previewVariant="";
    private int missingCells, previewOption;
    private void updatePreview(JsonObject message) {
        if (previewChoice.equals(message.get("preview").getAsString())) {
            previewVariant = message.get("variant").getAsString();
            missingCells = message.get("missing").getAsInt();
            previewOption = message.get("option").getAsInt();
            if (missingCells != 0 && previewChoice.equals(selected)) ghostRecipe = previewChoice;
            else if (missingCells == 0 && (screen instanceof FacilityScreen && status.isEmpty()
                    || screen instanceof InventoryScreen && !client.player.inventoryMenu.getResultSlot().getItem().isEmpty()))
                ghostRecipe = "";
        }
    }
    private String browseRevision="", requestedStation="";
    private record View(String id,String query,String category,boolean craftableOnly){}
    private final Deque<View> history=new ArrayDeque<>();
    private EditBox search;
    private final Checkbox craftable;
    private int page, ticks;
    private boolean received;
    private boolean craftableOnly;
    private String category="";
    private final int columns;
    private static final String[] CATEGORIES={"","tools","combat","building","technology","other"};
    private final String[] categories;
    private final int left, top, width;
    private InventoryRecipeBook(AbstractContainerScreen<?> screen) {
        this.screen = screen;
        categories=screen instanceof FacilityScreen facility&&!facility.getMenu().brewingPot()||screen instanceof PrimitiveFurnaceScreen?new String[]{"","tools","combat","building","technology","other","cooking"}:CATEGORIES;
        width=InventoryTabs.bookWidth(screen.width);
        columns=Math.max(2,Math.min(5,(width-16)/23));
        left=InventoryTabs.left(screen.width)-width-4;
        top=(screen.height-226)/2;
        ((ContainerScreenAccessor)screen).primitive$setLeft(InventoryTabs.left(screen.width));
        search = new EditBox(client.font, left + 7, top + 20, width - 14, 17, Component.translatable("primitive.search"));
        search.setMaxLength(50);
        search.setResponder(value -> { page = 0; rebuild(); });
        Screens.getWidgets(screen).add(search);
        craftable=Checkbox.builder(Component.translatable(width<112?"primitive.craftable_short":"primitive.craftable_only"),client.font)
            .pos(left+7,top+40).maxWidth(width-14).onValueChange((box,value)->{craftableOnly=value;page=0;rebuild();}).build();
        Screens.getWidgets(screen).add(craftable);
    }
    public static void attach(AbstractContainerScreen<?> screen) {
        var book = new InventoryRecipeBook(screen); BOOKS.put(screen, book);
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.remove(screen).register(removed -> BOOKS.remove(screen));
        book.send(new JsonObject());
    }
    public static InventoryRecipeBook get(AbstractContainerScreen<?> screen) { return BOOKS.get(screen); }
    public boolean hasCatalog() { return received; }
    public String selected() { return selected; }
    public boolean hasGhostPreview(){return !ghostRecipe.isEmpty();}
    public void tick() {
        // The initial hearth data slot can arrive after the screen is initialized.
        if (++ticks % 20 == 0 || !requestedStation.equals(RecipeBookPackets.station(screen.getMenu())))
            send(new JsonObject());
    }

    private void send(JsonObject json) {
        var menu = screen.getMenu();
        String station = RecipeBookPackets.station(menu);
        if (station.isEmpty()) return;
        requestedStation = station;
        json.addProperty("menu", menu.containerId);
        json.addProperty("station", station);
        json.addProperty("browse_revision", browseRevision);
        if (screen instanceof BrewingScreen) json.addProperty("brewing", true);
        else if (screen instanceof PrimitiveFurnaceScreen) json.addProperty("furnace", true);
        else if (screen instanceof FacilityScreen) json.addProperty("facility", true);
        request(json);
    }

    public static void request(JsonObject json) {
        if (ClientPlayNetworking.canSend(HandPayloads.Request.TYPE))
            ClientPlayNetworking.send(new HandPayloads.Request(json.toString()));
    }

    public static void receive(Minecraft client, JsonObject message) {
        if (client.player == null || !(client.gui.screen() instanceof AbstractContainerScreen<?> screen)
            || screen.getMenu() != client.player.containerMenu || !RecipeBookPackets.matches(screen.getMenu(), message)) return;
        var book = get(screen);
        if (book == null) return;
        if (message.has("preview")) book.updatePreview(message);
        else if (message.has("browse_recipes")) book.updateNavigation(message);
        else if (message.has("recipes")) book.update(message);
    }

    private void update(JsonObject message) {
        received = true;
        recipes = message.getAsJsonArray("recipes");
        selected = message.get("selected").getAsString();
        status = message.get("status").getAsString();
        if (status.startsWith("distiller_")) ghostRecipe = previewChoice;
        if(status.equals("return_space"))ghostRecipe=previewChoice="";
        else if(ghostRecipe.isEmpty()&&(status.equals("missing_tools")||status.equals("missing_materials_tools_or_space")))ghostRecipe=previewChoice.isEmpty()?selected:previewChoice;
        if(status.startsWith("crafted:"))ghostRecipe=previewChoice="";
        rebuild();
    }
    private void updateNavigation(JsonObject message){browseRevision=message.get("browse_revision").getAsString();}
    private String displayedId(){return ghostRecipe.isEmpty()?selected:ghostRecipe;}
    private Optional<JsonObject> displayed(){return recipes.asList().stream().map(JsonElement::getAsJsonObject).filter(row->row.get("id").getAsString().equals(displayedId())).findFirst();}
    private void back(){
        if(history.isEmpty())return;var view=history.removeLast();
        category=view.category;setCraftableOnly(view.craftableOnly);search.setValue(view.query);open(view.id);
    }
    public void select(String id) {
        history.clear();open(id);
    }
    /** Ingredient links use the ordinary grid/selection path, including server validation. */
    private void open(String id) {
        selected=id;previewChoice=id;previewVariant=id;missingCells=previewOption=0;status = "";
        ghostRecipe=java.util.stream.StreamSupport.stream(recipes.spliterator(),false).map(JsonElement::getAsJsonObject).anyMatch(row->row.get("id").getAsString().equals(id)&&!row.get("available").getAsBoolean())?id:"";
        JsonObject json = new JsonObject(); json.addProperty("select", id);
        displayed().map(row->RecipeBookPresentation.displayVariant(row,ticks))
            .filter(option->option.has("book_id")).ifPresent(option->{
                previewVariant=option.get("book_id").getAsString();
                json.addProperty("variant",previewVariant);
            });
        send(json);reveal(id);
    }
    private void setCraftableOnly(boolean value){
        if(craftable.selected()!=value)craftable.onPress(new MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(1,0)));
    }
    private void reveal(String id){
        var rows=filtered();
        if(rows.stream().noneMatch(row->row.get("id").getAsString().equals(id))){
            category="";setCraftableOnly(false);search.setValue("");rows=filtered();
        }
        for(int i=0;i<rows.size();i++)if(rows.get(i).get("id").getAsString().equals(id)){page=i/(columns*3);break;}
        rebuild();
    }
    private String name(JsonObject row) {
        if(row.has("recipe_label"))return Component.translatable(row.get("recipe_label").getAsString()).getString();
        String item=RecipeCatalog.item(row.getAsJsonObject("result").get("item").getAsString()).getDefaultInstance().getHoverName().getString();
        if(row.has("pot_stage"))item=Component.translatable("primitive.pot."+row.get("pot_stage").getAsString()).getString();
        if(row.has("herbs"))item+="("+String.join(", ",row.getAsJsonArray("herbs").asList().stream().map(e->dev.primitivesurvival.brewing.BrewingItems.herbName(e.getAsString()).getString()).toList())+")";
        return item;
    }
    private List<JsonObject> filtered() {
        String value = search.getValue().toLowerCase(Locale.ROOT);
        return java.util.stream.StreamSupport.stream(recipes.spliterator(), false).map(JsonElement::getAsJsonObject)
            .filter(row -> name(row).toLowerCase(Locale.ROOT).contains(value)||row.has("book_interchangeable")&&row.getAsJsonArray("book_requirements").asList().stream().map(JsonElement::getAsJsonObject).anyMatch(option->option.has("herbs") && name(option).toLowerCase(Locale.ROOT).contains(value) || RecipeCatalog.item(option.getAsJsonObject("result").get("item").getAsString()).getDefaultInstance().getHoverName().getString().toLowerCase(Locale.ROOT).contains(value)))
            .filter(row -> category.isEmpty()||RecipeBookPresentation.category(row).equals(category))
            .filter(row -> !craftableOnly||row.get("available").getAsBoolean()).toList();
    }
    private void rebuild() {
        Screens.getWidgets(screen).removeAll(buttons); buttons.clear();
        int capacity=columns*3;
        var rows = filtered(); int pages = Math.max(1, (rows.size()+capacity-1)/capacity); page = Math.min(page, pages - 1);
        for (int i=page*capacity;i<Math.min(rows.size(),(page+1)*capacity);i++) {
            var row = rows.get(i); int index=i%capacity;
            var button = new RecipeButton(left+8+index%columns*23,top+62+index/columns*23,row);
            buttons.add(button);
        }
        buttons.add(Button.builder(Component.literal("<"), b -> { page = Math.max(0, page - 1); rebuild(); }).bounds(left + 7, top + 134, 22, 16).build());
        buttons.add(Button.builder(Component.literal(">"), b -> { page = Math.min(pages - 1, page + 1); rebuild(); }).bounds(left + width - 29, top + 134, 22, 16).build());
        var back=Button.builder(Component.literal("↶"),b->back()).bounds(left+width/2-11,top+134,22,16).build();back.active=!history.isEmpty();back.setTooltip(Tooltip.create(Component.translatable("primitive.recipe.back")));buttons.add(back);
        ItemStack[] icons={new ItemStack(Items.BOOK),new ItemStack(ModItems.STONE_AXE),new ItemStack(ModItems.PRIMITIVE_SHIELD),new ItemStack(Items.OAK_PLANKS),new ItemStack(ModItems.BELLOWS),new ItemStack(ModItems.PLANT_FIBER),new ItemStack(Items.COOKED_BEEF)};
        for(int i=0;i<categories.length;i++)buttons.add(new Bookmark(left-19,top+20+i*23,categories[i],icons[i]));
        Screens.getWidgets(screen).addAll(buttons);
    }
    private String toolsLine(JsonObject row) {
        List<String> options = new ArrayList<>();
        for (var entry : row.getAsJsonArray("tools")) {
            List<String> roles = new ArrayList<>();
            entry.getAsJsonObject().keySet().stream().sorted().forEach(role -> roles.add(Component.translatable("primitive.function." + role).getString()));
            options.add(String.join(" + ", roles));
        }
        return options.stream().allMatch(String::isEmpty) ? Component.translatable("primitive.no_tools").getString() : String.join(" / ", options);
    }
    private String details(JsonObject row) {
        String text=name(row);
        if (row.has("apparatus_problem"))
            text += "\n" + Component.translatable("primitive.status." + row.get("apparatus_problem").getAsString()).getString();
        if(row.has("blaze_fuel"))text+="\n"+Component.translatable("primitive.casting.fuel").getString();
        if(row.has("tools_available")&&!row.get("tools_available").getAsBoolean()){
            var tools=new ArrayList<String>();
            if(row.has("missing_tools"))for(var option:row.getAsJsonArray("missing_tools"))tools.add(String.join(" + ",option.getAsJsonArray().asList().stream().map(e->Component.translatable("primitive.function."+e.getAsString()).getString()).toList()));
            text+="\n"+Component.translatable("primitive.missing_tools",tools.isEmpty()?toolsLine(row):String.join(" / ",tools)).getString();
        }
        return text;
    }
    public boolean contains(double x, double y) { return x >= left-19 && x < left + width && y >= top && y < top + 226; }
    private String panelDetails(JsonObject row){
        var variant=RecipeBookPresentation.displayVariant(row,ticks);
        if(!variant.has("book_id"))return details(row);
        var shown=ghostRecipe.isEmpty()?row:previewRow(row);
        return details(row)+"\n"+variantName(shown);
    }
    private String variantName(JsonObject variant){
        if (variant.has("herbs")) return String.join(", ", variant.getAsJsonArray("herbs").asList().stream()
            .map(e -> dev.primitivesurvival.brewing.BrewingItems.herbName(e.getAsString()).getString()).toList());
        if (variant.has("book_variant_label")) return Component.translatable(variant.get("book_variant_label").getAsString()).getString();
        return RecipeCatalog.item(variant.getAsJsonObject("result").get("item").getAsString())
            .getDefaultInstance().getHoverName().getString();
    }
    public boolean clickResult(MouseButtonEvent event) {
        int x = ((ContainerScreenAccessor)screen).primitive$getLeft(), y = ((ContainerScreenAccessor)screen).primitive$getTop();
        if (event.x() < x + 163 || event.x() >= x + 181 || event.y() < y + 33 || event.y() >= y + 51 || (event.button() != 1 && event.button() != 3)) return false;
        ((ContainerScreenAccessor)screen).primitive$skipRelease(true);
        if(screen instanceof InventoryScreen && screen.getMenu().getSlot(0).getItem().isEmpty())return true;
        if (screen instanceof InventoryScreen || !selected.isEmpty()) {
            JsonObject json = new JsonObject(); json.addProperty("craft", true);
            if(!(screen instanceof InventoryScreen))json.addProperty("recipe", selected);
            json.addProperty("count", event.hasShiftDown() ? 64 : 1); json.addProperty("quick_move", event.hasShiftDown()); send(json);
        }
        return true;
    }
    public void draw(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        panel(g, left, top, width, 226);
        g.centeredText(client.font, Component.translatable("primitive.recipe_book"), left + width / 2, top + 6, 0xFF404040);
        var rows = filtered();
        g.centeredText(client.font, (page + 1) + "/" + Math.max(1,(rows.size()+columns*3-1)/(columns*3)),left+width/2,top+138,0xFF404040);
        var chosen=displayed();
        chosen.ifPresent(row->ghosts(g,row,mouseX,mouseY));
        String text = chosen.map(this::panelDetails).orElse(Component.translatable("primitive.select_recipe").getString());
        int y = top + 156;
        for (String line : text.split("\n")) {
            if (y > top + 216) break;
            boolean missingApparatus = chosen.isPresent() && chosen.get().has("apparatus_problem")
                && line.equals(Component.translatable("primitive.status." + chosen.get().get("apparatus_problem").getAsString()).getString());
            boolean missing = missingApparatus || line.startsWith(Component.translatable("primitive.missing_tools_prefix").getString());
            g.text(client.font, client.font.plainSubstrByWidth(line, width - 12), left + 6, y,
                missing ? 0xFFAA3030 : 0xFF404040, false);
            y += 10;
        }
        if (!status.isEmpty() && !status.startsWith("crafted:") && !status.startsWith("distiller_")
            && !status.equals("missing_materials_tools_or_space")) {
            g.text(client.font, client.font.plainSubstrByWidth(Component.translatable("primitive.status." + status).getString(), 180),
                ((ContainerScreenAccessor)screen).primitive$getLeft() + 6, ((ContainerScreenAccessor)screen).primitive$getTop() + 74, 0xFFAA3030, false);
        }
    }
    private JsonObject previewRow(JsonObject row) {
        if (row.has("book_requirements")) {
            for (var option : row.getAsJsonArray("book_requirements")) {
                var variant = option.getAsJsonObject();
                if (variant.has("book_id") && previewVariant.equals(variant.get("book_id").getAsString())) return variant;
            }
        }
        return row;
    }

    private record Ghost(int x,int y,int cell,int count,Set<String> items,String item,boolean craftable,boolean missing,boolean occupied) { boolean contains(double px,double py){return px>=x&&px<x+16&&py>=y&&py<y+16;} }
    private List<Ghost> ghostCells(JsonObject row){
        if(!row.get("id").getAsString().equals(ghostRecipe))return List.of();
        String recipeId=row.get("id").getAsString();row=previewRow(row);
        var recipe=RecipeCatalog.resolve(recipeId,row,true);var result=new ArrayList<Ghost>();
        int x=((ContainerScreenAccessor)screen).primitive$getLeft(),y=((ContainerScreenAccessor)screen).primitive$getTop();
        int option = Math.min(previewOption, recipe.materialOptions().size()-1);
        var materials=recipe.materialOptions().get(option);
        var cells=dev.primitivesurvival.crafting.RecipeLayout.cells(row,option,materials);
        for(var cell:cells){
            var ingredient=materials.get(cell.ingredient());int px,py;
            var slots=screen instanceof InventoryScreen?client.player.inventoryMenu.getInputGridSlots():screen.getMenu().slots;
            int index=screen instanceof PrimitiveFurnaceScreen?0:cell.slot();var slot=slots.get(index);
            boolean missing=(missingCells & 1 << cell.slot())!=0;
            boolean occupied=!slot.getItem().isEmpty();
            if(occupied&&!missing)continue;
            px=x+slot.x;py=y+slot.y;
            String item;
            if(option==0) item=RecipeBookPresentation.ingredientItem(row,cell.slot(),ticks);
            else {
                var choices=ingredient.items().stream().sorted().toList();
                item=choices.get(Math.floorMod(ticks/20,choices.size()));
            }
            result.add(new Ghost(px,py,cell.slot(),cell.count(),ingredient.items(),item,RecipeBookPresentation.canCraftIngredient(recipes,row,cell.slot(),item),missing,occupied));
        }
        return result;
    }
    private void ghosts(GuiGraphicsExtractor g,JsonObject row,int mx,int my){
        for(var ghost:ghostCells(row)){
            var stack=RecipeBookPresentation.ingredientStack(previewRow(row),ghost.cell,ghost.item,ghost.count);
            if(!ghost.occupied){
                g.item(stack,ghost.x,ghost.y);
                g.fill(ghost.x,ghost.y,ghost.x+16,ghost.y+16,0xA0C6C6C6);
            }
            if(ghost.missing)g.fill(ghost.x,ghost.y+1,ghost.x+3,ghost.y+4,0xFFE33737);
            if(ghost.craftable)g.fill(ghost.x+13,ghost.y+1,ghost.x+16,ghost.y+4,0xFF47D54A);
            if(!ghost.occupied&&ghost.contains(mx,my))g.setTooltipForNextFrame(stack.getHoverName(),mx,my);
        }
    }
    public boolean clickIngredient(MouseButtonEvent event){
        if(event.button()!=1)return false;
        if(!screen.getMenu().getCarried().isEmpty())return false;
        var source=displayed();if(source.isEmpty())return false;
        for(var ghost:ghostCells(source.get()))if(!ghost.occupied&&ghost.contains(event.x(),event.y())){
            var next=RecipeBookPresentation.producer(recipes,source.get(),ghost.cell,Set.of(ghost.item));
            if(next.isPresent()){
                if(history.size()==64)history.removeFirst();history.addLast(new View(displayedId(),search.getValue(),category,craftableOnly));
                open(next.get().get("id").getAsString());
            }
            ((ContainerScreenAccessor)screen).primitive$skipRelease(true);return true;
        }
        return false;
    }
    public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF373737);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 3, y + h - 3, x + w - 3, y + h - 1, 0xFF555555);
    }
    private final class Bookmark extends Button {
        private final String key;private final ItemStack icon;
        Bookmark(int x,int y,String key,ItemStack icon){
            super(x,y,20,22,Component.translatable("primitive.category."+(key.isEmpty()?"all":key)),button->{category=key;page=0;rebuild();},DEFAULT_NARRATION);
            this.key=key;this.icon=icon;setTooltip(Tooltip.create(getMessage()));
        }
        @Override protected void extractContents(GuiGraphicsExtractor g,int mx,int my,float delta){
            panel(g,getX(),getY(),getWidth(),getHeight());if(key.equals(category))g.fill(getX()+2,getY()+2,getX()+18,getY()+20,0xFFB7C991);g.item(icon,getX()+2,getY()+3);
        }
    }
    private final class RecipeButton extends Button {
        private final JsonObject row;
        private final ItemStack item;
        private int displayStep=-1;
        private ItemStack displayedItem;
        RecipeButton(int x, int y, JsonObject row) {
            super(x, y, 22, 22, Component.literal(name(row)), button -> select(row.get("id").getAsString()), DEFAULT_NARRATION);
            this.row = row; item = RecipeCatalog.item(row.getAsJsonObject("result").get("item").getAsString()).getDefaultInstance();
            if(row.has("pot_stage")){String stage=row.get("pot_stage").getAsString();item.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,net.minecraft.resources.Identifier.parse("primitive_survival:pot_"+(stage.contains("mead")?"mead":stage.equals("mash")?"mash":"beer")));}
            if(dev.primitivesurvival.metallurgy.MeteoricFinish.operation(row))item.applyComponents(dev.primitivesurvival.metallurgy.MeteoricFinish.finish(item).getComponentsPatch());
            setTooltip(Tooltip.create(Component.literal(details(row))));
        }
        @Override protected void extractContents(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
            boolean active = screen instanceof FacilityScreen && row.get("id").getAsString().equals(selected)
                && ghostRecipe.isEmpty() && row.has("book_cycle_layout") && row.get("book_cycle_layout").getAsBoolean();
            int step = active ? -2 : ticks / 20;
            if (displayStep != step) {
                displayStep = step;
                var variant = RecipeBookPresentation.displayVariant(row, ticks);
                displayedItem = active || !row.has("book_interchangeable") ? item : RecipeBookPresentation.resultStack(row, ticks);
                if (variant.has("book_id")) {
                    var shown = active ? row : variant;
                    setTooltip(Tooltip.create(Component.literal(details(row) + "\n" + variantName(shown))));
                }
            }
            extractDefaultSprite(graphics);
            if (row.get("id").getAsString().equals(selected)) graphics.fill(getX() + 1, getY() + 1, getX() + 21, getY() + 21, 0xFF8EBE62);
            graphics.item(displayedItem, getX() + 3, getY() + 3);
            if (row.get("available").getAsBoolean()) graphics.fill(getX() + 18, getY() + 2, getX() + 21, getY() + 5, 0xFF47D54A);
        }
    }
}
