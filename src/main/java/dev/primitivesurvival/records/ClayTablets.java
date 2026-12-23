package dev.primitivesurvival.records;

import com.google.gson.JsonObject;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.brewing.PotBrews;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.Level;

public final class ClayTablets {
    public static final int MAX_PAGES=2,GLYPH_COLUMNS=18,GLYPH_ROWS=14,GLYPHS_PER_PAGE=GLYPH_COLUMNS*GLYPH_ROWS;
    public static Item ITEM, GOLD;
    /** Client clock only; no 20-tick-per-second full-book NBT updates are needed for the gauge. */
    public static volatile long clientTime;
    public static void initialize(){var id=Identifier.parse("primitive_survival:clay_tablet");ITEM=Registry.register(BuiltInRegistries.ITEM,id,new ClayTabletItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1).component(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY).component(ModComponents.TABLET_STATE,TabletState.EMPTY)));
        var lesson=dev.primitivesurvival.crafting.RecipeLessons.NETHERITE;
        var gold=Identifier.parse("primitive_survival:netherite_casting_tablet");
        GOLD=Registry.register(BuiltInRegistries.ITEM,gold,new ClayTabletItem(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM,gold)).stacksTo(1)
            .component(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY)
            .component(ModComponents.TABLET_STATE,new TabletState(-1,2400,true,true))
            .component(ModComponents.TABLET_LESSON,lesson.id)));
    }
    public static final int GOLD_COLUMNS=9, GOLD_ROWS=8;
    // A-Z select bitmap cells only. Each row samples without replacement.
    private static String goldSymbols(java.util.random.RandomGenerator random) {
        var text=new StringBuilder(GOLD_COLUMNS*GOLD_ROWS);
        for(int row=0;row<GOLD_ROWS;row++){
            var pool=new StringBuilder("ABCDEFGHIJKLMNOPQRSTUVWXYZ");
            for(int col=0;col<GOLD_COLUMNS;col++){
                int slot;
                do {
                    slot=random.nextInt(pool.length());
                } while(row>0 && (pool.charAt(slot)==text.charAt(text.length()-GOLD_COLUMNS)
                        || pool.charAt(slot)==text.charAt(text.length()-1)));
                text.append(pool.charAt(slot));
                pool.deleteCharAt(slot);
            }
        }
        return text.toString();
    }
    public static String goldPage(String saved) {
        if(saved.length()==GOLD_COLUMNS*GOLD_ROWS && saved.chars().allMatch(c->c>='A' && c<='Z'))return saved;
        // Render legacy inscriptions without changing their saved text.
        return goldSymbols(new java.util.Random(saved.hashCode()));
    }
    private static void inscribeGold(ItemStack stack) {
        String page=goldSymbols(java.util.concurrent.ThreadLocalRandom.current());
        stack.set(DataComponents.WRITABLE_BOOK_CONTENT,new WritableBookContent(java.util.List.of(
            net.minecraft.server.network.Filterable.passThrough(page))));
    }
    public static ItemStack goldTablet() {
        var stack=new ItemStack(GOLD);
        inscribeGold(stack);
        return stack;
    }
    public static boolean is(ItemStack stack){return !stack.isEmpty()&&(stack.getItem()==ITEM||stack.getItem()==GOLD);}
    public static TabletState state(ItemStack stack){return stack.getOrDefault(ModComponents.TABLET_STATE,TabletState.EMPTY);}
    public static boolean written(ItemStack stack){return stack.is(GOLD)||stack.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY).getPages(false).anyMatch(text->!text.isBlank());}
    public static int elapsed(ItemStack stack,long now){var s=state(stack);return s.started()<0?0:(int)Math.min(s.dryingTicks(),Math.max(0,now-s.started()));}
    public static boolean locked(ItemStack stack,Level level){return locked(stack,PotBrews.now(level));}
    public static boolean locked(ItemStack stack,long now){var s=state(stack);return is(stack)&&(s.fired()||s.started()>=0&&elapsed(stack,now)>=s.dryingTicks());}
    public static void refresh(ItemStack stack,Level level){
        if(!is(stack))return;
        if(stack.is(GOLD)){
            // Loot tables and creative inventory create a default stack without a page.
            if(stack.getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT,WritableBookContent.EMPTY).pages().isEmpty())
                inscribeGold(stack);
            return;
        }
        var s=state(stack);
        if(s.started()<0&&written(stack)&&!s.fired()){s=new TabletState(PotBrews.now(level),s.dryingTicks(),false,s.glyphs());stack.set(ModComponents.TABLET_STATE,s);}
        String model="clay_tablet"+(s.fired()?"_fired":"")+(written(stack)?"_written":"");var id=Identifier.parse("primitive_survival:"+model);if(!id.equals(stack.get(DataComponents.ITEM_MODEL)))stack.set(DataComponents.ITEM_MODEL,id);
    }
    public static boolean firing(JsonObject row){return row.has("operation")&&row.get("operation").getAsString().equals("fire_clay_tablet");}
    public static boolean validMaterial(JsonObject row,ItemStack stack){return !firing(row)||is(stack)&&!state(stack).fired();}
    public static ItemStack fire(ItemStack stack){if(!is(stack)||state(stack).fired())return ItemStack.EMPTY;var result=stack.copyWithCount(1);var s=state(stack);result.set(ModComponents.TABLET_STATE,new TabletState(s.started(),s.dryingTicks(),true,s.glyphs()));result.set(DataComponents.ITEM_MODEL,Identifier.parse("primitive_survival:clay_tablet_fired"+(written(result)?"_written":"")));return result;}
    public static ItemStack output(JsonObject row,Container grid){if(!firing(row))return ItemStack.EMPTY;for(int i=0;i<Math.min(9,grid.getContainerSize());i++)if((!(grid instanceof dev.primitivesurvival.metallurgy.FacilityBlockEntity hearth)||hearth.materials().contains(i))&&is(grid.getItem(i))&&validMaterial(row,grid.getItem(i)))return fire(grid.getItem(i));return ItemStack.EMPTY;}
    public static ItemStack glyphRecord(java.util.List<String> pages){if(pages.size()>MAX_PAGES)throw new IllegalArgumentException("A clay tablet has at most two pages");var result=new ItemStack(ITEM);result.set(DataComponents.WRITABLE_BOOK_CONTENT,new WritableBookContent(pages.stream().map(net.minecraft.server.network.Filterable::passThrough).toList()));result.set(ModComponents.TABLET_STATE,new TabletState(-1,2400,true,true));result.set(DataComponents.ITEM_MODEL,Identifier.parse("primitive_survival:clay_tablet_fired_written"));return result;}
    private ClayTablets(){}
}
