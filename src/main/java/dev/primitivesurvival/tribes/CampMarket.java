package dev.primitivesurvival.tribes;

import com.google.gson.*;
import dev.primitivesurvival.dimensions.PiglinMarket;
import dev.primitivesurvival.ModComponents;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.brewing.BrewingItems;
import dev.primitivesurvival.brewing.BrewingData;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.crafting.RecipeLessons;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tutorial.TutorialFinale;
import java.util.*;
import java.util.function.DoubleSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;

/** Hidden gold-equivalent judgement. Every traded stack comes from finite server-owned inventories. */
public final class CampMarket {
    public static final long STOCK_IDLE_TICKS = 72_000;
    private static final int MAX_CASH = 64;
    private static final int FIRST_GOODS_SLOT = 2;
    private static final int STOCK_LIMIT = 14;
    private static Map<String,Double> values;
    private static Map<net.minecraft.tags.TagKey<Item>,Double> tagValues=Map.of();
    private static Map<String,Double> values(){
        if(values==null)try(var in=CampMarket.class.getResourceAsStream("/data/primitive_survival/settlements/values.json");var reader=new java.io.InputStreamReader(Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)){
            var result=new HashMap<String,Double>();var tags=new HashMap<net.minecraft.tags.TagKey<Item>,Double>();for(var e:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
                double value=e.getValue().getAsDouble();var id=Identifier.parse(e.getKey().startsWith("#")?e.getKey().substring(1):e.getKey());if(!Double.isFinite(value)||value<0||value>100000||!e.getKey().startsWith("#")&&!BuiltInRegistries.ITEM.containsKey(id))throw new IllegalArgumentException("Unknown or invalid trade valuation "+e.getKey());if(e.getKey().startsWith("#"))tags.put(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,id),value);else result.put(e.getKey(),value);
            }tagValues=Map.copyOf(tags);values=Map.copyOf(result);
        }catch(java.io.IOException e){throw new IllegalStateException(e);}return values;
    }
    public static void seed(TribeNpc npc,SimpleContainer stock){
        var r=new Random(npc.getUUID().getMostSignificantBits()^npc.getUUID().getLeastSignificantBits());
        if(npc.barbarian()){stock.setItem(0,new ItemStack(Items.BEEF,1+r.nextInt(4)));return;}
        stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,3+r.nextInt(npc.job().equals("merchant")?46:24)));
        fillGoods(npc, stock, r, false);
    }
    static boolean managesStock(TribeNpc npc) {
        return !npc.barbarian() && !npc.entityTags().contains(TutorialFinale.RESIDENT)
            && !npc.entityTags().contains(TutorialFinale.MERCHANT);
    }
    private static boolean stocksTablets(TribeNpc npc) {
        return managesStock(npc) && Math.floorMod(npc.getUUID().hashCode(), 5) == 0;
    }
    static void addTablets(TribeNpc npc, SimpleContainer stock) {
        if (!stocksTablets(npc)) return;
        var present = EnumSet.noneOf(RecipeLessons.class);
        for (int index=0; index<stock.getContainerSize(); index++) {
            var lesson = RecipeLessons.onTablet(stock.getItem(index));
            if (lesson != null) present.add(lesson);
        }
        for (var lesson : RecipeLessons.values()) {
            if (lesson.soldBy(npc) && !present.contains(lesson)) MaterialPouch.insert(stock, lesson.tablet());
        }
    }
    static void limitCash(Container stock) {
        int remaining = MAX_CASH;
        for (int slot = 0; slot < stock.getContainerSize(); slot++) {
            var stack = stock.getItem(slot);
            if (!stack.is(Minerals.GOLD_COIN)) continue;
            int kept = Math.min(stack.getCount(), remaining);
            if (kept < stack.getCount()) stock.setItem(slot, stack.copyWithCount(kept));
            remaining -= kept;
        }
    }
    static void refreshStock(TribeNpc npc, SimpleContainer stock, long now) {
        int cash = stock.countItem(Minerals.GOLD_COIN);
        // Restocking spends a quarter of the existing cash, rounded up.
        double proceeds = cash - Math.ceil(cash / 4.0);
        for (int slot = 0; slot < stock.getContainerSize(); slot++) {
            var stack = stock.getItem(slot);
            if (!stack.is(Minerals.GOLD_COIN) && !stack.is(Minerals.COUNTERFEIT_GOLD_COIN)) {
                proceeds += conditionValue(stack, false) * stack.getCount();
            }
        }
        stock.clearContent();
        int coins = (int) Math.min(Math.floor(proceeds + 1e-8), MAX_CASH);
        if (coins > 0) stock.setItem(0, new ItemStack(Minerals.GOLD_COIN, coins));
        fillGoods(npc, stock, new Random(npc.getUUID().getMostSignificantBits() ^ npc.getUUID().getLeastSignificantBits() ^ now), true);
    }
    private static void fillGoods(TribeNpc npc, SimpleContainer stock, Random r, boolean restock) {
        int slot = FIRST_GOODS_SLOT;
        if (stocksTablets(npc)) {
            for (var lesson : RecipeLessons.values()) {
                if (lesson.soldBy(npc)) stock.setItem(slot++, lesson.tablet());
            }
        }
        if (restock && npc.hunter()) stock.setItem(slot++, new ItemStack(Archery.ARROW, 6 + r.nextInt(11)));
        for(var o:TribeData.culture(npc.culture()).offers()){
            if(!TribeLoadouts.allowedAtSpawn(o.item()))continue;
            if(slot>=STOCK_LIMIT)break;
            var item=BuiltInRegistries.ITEM.getValue(Identifier.parse(o.item()));
            int count=Math.max(1,Math.min(item.getDefaultMaxStackSize(),o.count()*(1+r.nextInt(3))));
            if(npc.pale()&&item==BrewingItems.STIMULANT){
                var herbs=BrewingData.ultimateHerbs(true);
                int full=(1<<herbs.size())-1;
                var masks=new ArrayList<Integer>();for(int m=1;m<=full;m++)masks.add(m);Collections.shuffle(masks,r);
                for(int bottle=0;bottle<count&&slot<STOCK_LIMIT;bottle++){
                    int mask=masks.get(bottle);
                    var ingredients=new ArrayList<String>();
                    for(int h=0;h<herbs.size();h++)if((mask&(1<<h))!=0)ingredients.add(herbs.get(h));
                    boolean ultimate=mask==full && PrimitiveDifficulty.realistic(npc.level());
                    var drink=new ItemStack(ultimate?BrewingItems.ULTIMATE:BrewingItems.STIMULANT);
                    drink.set(ModComponents.HERBAL_DOSE,BrewingData.dose(ingredients));
                    stock.setItem(slot++,drink);
                }
            }else stock.setItem(slot++,new ItemStack(item,count));
        }
        var goods = new ArrayList<>(List.of(ModItems.PLANT_FIBER, ModItems.RESIN, ModItems.ROPE, ModItems.ANIMAL_FAT,
            ModItems.HORSEHAIR, ModItems.BRANCH, ModItems.CHERT_FLAKE, ModItems.OBSIDIAN_FLAKE, ModItems.STONE_KNIFE,
            ModItems.STONE_HAMMER, Items.LEATHER, Items.BONE, Items.FEATHER, Items.CLAY_BALL, Items.CHARCOAL,
            Items.DRIED_KELP, Items.GLASS_BOTTLE, BrewingItems.EMMER, BrewingItems.CHILI, BrewingItems.TEA,
            BrewingItems.COCA, BrewingItems.WILLOW, Minerals.TIN_NUGGET, Minerals.BRONZE_NUGGET, Minerals.WHETSTONE));
        if (npc.pale()) goods.add(BrewingItems.GINSENG);
        Collections.shuffle(goods, r);
        for (var item : goods) {
            if (slot >= STOCK_LIMIT) break;
            if (stock.countItem(item) == 0) stock.setItem(slot++, new ItemStack(item, Math.min(item.getDefaultMaxStackSize(), 1+r.nextInt(5))));
        }
        stock.setChanged();
    }
    private static boolean coin(ItemStack item){return item.is(Minerals.GOLD_COIN)||item.is(Minerals.COUNTERFEIT_GOLD_COIN);}
    public static double baseValue(ItemStack item){
        var rough=Minerals.RETIRED_GEMS.get(item.getItem());if(rough!=null)return baseValue(item.transmuteCopy(rough));
        if(item.isEmpty())return 0;
        var lesson=RecipeLessons.onTablet(item);
        if(lesson!=null)return lesson.price;
        var prices=values();if(dev.primitivesurvival.brewing.PotBrews.alcohol(item))return listedValue(new ItemStack(dev.primitivesurvival.brewing.PotBrews.content(item).stage().equals("mead")?dev.primitivesurvival.brewing.BrewingItems.MEAD:dev.primitivesurvival.brewing.BrewingItems.BEER),prices);
        if (item.is(Items.FISHING_ROD)) return fishingRodValue(item, prices);
        double result=infusion(item)?listedValue(new ItemStack(dev.primitivesurvival.brewing.BrewingItems.SPIRIT),prices)+herbValue(item,prices):listedValue(item,prices);
        if(dev.primitivesurvival.metallurgy.MeteoricFinish.gear(item)&&dev.primitivesurvival.metallurgy.MeteoricFinish.etched(item))result+=50;return result;
    }
    private static double listedValue(ItemStack stack,Map<String,Double> prices){Double base=prices.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());if(base==null)for(var e:tagValues.entrySet())if(stack.is(e.getKey())){base=e.getValue();break;}return base==null?.01:base;}
    private static double fishingRodValue(ItemStack rod, Map<String,Double> prices) {
        // Existing rods already store hook strength in the native max-damage component.
        Item hook = switch (rod.getMaxDamage()) {
            case 32 -> ModItems.BONE_FISHING_HOOK;
            case 64 -> ModItems.BRONZE_FISHING_HOOK;
            case 96 -> ModItems.IRON_FISHING_HOOK;
            default -> null;
        };
        double value = hook == null ? .01
            : listedValue(ModItems.THICK_BRANCH.getDefaultInstance(), prices)
                + listedValue(ModItems.ROPE.getDefaultInstance(), prices)
                + listedValue(hook.getDefaultInstance(), prices);

        int tackle = FishingTackle.on(rod);
        if (FishingTackle.has(tackle, FishingTackle.FLOAT)) {
            value += listedValue(ModItems.FISHING_FLOAT.getDefaultInstance(), prices);
        }
        if (FishingTackle.has(tackle, FishingTackle.SINKER)) {
            value += listedValue(Minerals.LEAD_NUGGET.getDefaultInstance(), prices);
        }
        return value;
    }
    private static boolean infusion(ItemStack stack){return stack.is(dev.primitivesurvival.brewing.BrewingItems.STIMULANT)||stack.is(dev.primitivesurvival.brewing.BrewingItems.RESTORATIVE)||stack.is(dev.primitivesurvival.brewing.BrewingItems.ULTIMATE);}
    private static double herbValue(ItemStack stack,Map<String,Double> prices){var dose=stack.get(dev.primitivesurvival.ModComponents.HERBAL_DOSE);if(dose==null)return 0;double total=0;var herbs=dev.primitivesurvival.brewing.BrewingData.data().getAsJsonObject("herbs");for(String key:new LinkedHashSet<>(dose.herbs())){var herb=herbs.getAsJsonObject(key);if(herb!=null)total+=listedValue(new ItemStack(dev.primitivesurvival.crafting.RecipeCatalog.item(herb.get("item").getAsString())),prices);}return total;}
    /** One-time old initial-stock migration; later player barter remains actual property. */
    public static void removeLegacyCrops(SimpleContainer stock){for(int i=0;i<stock.getContainerSize();i++){var s=stock.getItem(i);if(s.is(Items.WHEAT))stock.setItem(i,s.transmuteCopy(dev.primitivesurvival.brewing.BrewingItems.EMMER));else if(s.is(Items.CARROT))stock.setItem(i,s.transmuteCopy(dev.primitivesurvival.ModItems.PLANT_FIBER));}}
    public static double value(TradePartner npc,ItemStack item,boolean npcGiving){
        return value(npc,item,npcGiving,null);
    }
    public static double value(TradePartner npc,ItemStack item,boolean npcGiving,net.minecraft.world.entity.player.Player player){
        return conditionValue(item,npcGiving,npc instanceof PiglinMarket.Partner)*item.getCount()*(coin(item)?1:priceFactor(npc,player,npcGiving));
    }
    private static double conditionValue(ItemStack item,boolean npcGiving){return conditionValue(item,npcGiving,false);}
    private static double conditionValue(ItemStack item,boolean npcGiving,boolean piglin){
        if(item.isEmpty()||(!npcGiving&&RecipeLessons.onTablet(item)!=null))return 0;
        // Show face value in the offer. Authentication happens when the buyer confirms.
        if(piglin && item.is(Minerals.COUNTERFEIT_GOLD_COIN)) return 1;
        double base=piglin?PiglinMarket.price(item):baseValue(item);
        if (!piglin && item.is(ModItems.POISON_BOWL)) {
            // The fired bowl comes back after the last dose. Only the poison wears away.
            double bowl = baseValue(new ItemStack(ModItems.FIRED_BOWL));
            base = bowl + (base - bowl) * dev.primitivesurvival.combat.PoisonArrows.remaining(item)
                / dev.primitivesurvival.combat.PoisonArrows.DOSES;
        } else if(item.isDamageableItem())base*=Math.max(.02,1-item.getDamageValue()/(double)Math.max(1,item.getMaxDamage()));
        if(item.has(dev.primitivesurvival.ModComponents.TORCH_DEADLINE)&&item.get(dev.primitivesurvival.ModComponents.TORCH_DEADLINE)<=dev.primitivesurvival.fire.LightingClock.now())return 0;
        return base;
    }
    private static double priceFactor(TradePartner npc,net.minecraft.world.entity.player.Player player,boolean npcGiving){
        double temperament=Math.floorMod(npc.entity().getUUID().hashCode(),13)/100D;
        return MolarReputation.tradeFactor(npc,player,npcGiving?1.05+temperament:.92-temperament/2);
    }
    public static int judgement(TradePartner npc,Container give,Container take){
        return judgement(npc,give,take,null);
    }
    public static int judgement(TradePartner npc,Container give,Container take,net.minecraft.world.entity.player.Player player){
        if(npc instanceof TribeNpc tribe && tribe.pale()){
            for(int i=0;i<give.getContainerSize();i++)if(PaleCombatDrinking.hasNetherHerb(give.getItem(i)))return 2;
        }
        var tutorial=dev.primitivesurvival.tutorial.TutorialFinale.judgement(npc,give,take,player);if(tutorial!=null)return tutorial;
        if(give.isEmpty()&&take.isEmpty())return 0;
        if (npc instanceof PiglinMarket.Partner) {
            for (int i=0;i<give.getContainerSize();i++)
                if (!give.getItem(i).isEmpty() && !coin(give.getItem(i)) && PiglinMarket.price(give.getItem(i))<=0) return 2;
        }
        double offered=0,requested=0;for(int i=0;i<give.getContainerSize();i++)offered+=value(npc,give.getItem(i),false,player);for(int i=0;i<take.getContainerSize();i++)requested+=value(npc,take.getItem(i),true,player);
        if(offered>0&&offered+1e-8>=requested)return 1;
        // Qualitative feedback only: the existing exact acceptance rule is unchanged.
        return requested>0&&offered>0&&offered+1e-8>=requested*.9?8:2;
    }
    private static SimpleContainer copy(Container container){return new SimpleContainer(java.util.stream.IntStream.range(0,container.getContainerSize()).mapToObj(i->container.getItem(i).copy()).toArray(ItemStack[]::new));}
    /** Items have already entered the two escrow trays; all capacity/detection work precedes commit. */
    public static int exchange(ServerPlayer player,TradePartner npc,Container give,Container take,DoubleSupplier random){
        if(dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(player.level()))for(var bag:List.of(give,take))for(int i=0;i<bag.getContainerSize();i++)
            if(dev.primitivesurvival.difficulty.EraContent.hidden(bag.getItem(i)))return 4;
        if(!npc.tradeAllowed(player)||!player.isAlive()||player.isSpectator()||!player.isWithinEntityInteractionRange(npc.entity(),4))return 4;
        if(npc instanceof PiglinMarket.Partner && give.countItem(Minerals.COUNTERFEIT_GOLD_COIN)>0){
            npc.caught(player);
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("primitive.trade.caught"));
            return 3;
        }
        int judgment=judgement(npc,give,take,player);if(judgment!=1)return judgment;
        var liveStock=npc.stock();
        var savings=npc instanceof PiglinMarket.Partner pig ? pig.primitive$inventory().savings : null;
        var reserve=savings==null ? null : copy(savings);
        var stock=copy(liveStock);var inventory=new SimpleContainer(36);for(int i=0;i<36;i++)inventory.setItem(i,player.getInventory().getItem(i).copy());var pouch=copy(MaterialPouch.get(player));
        int cashRoom = npc instanceof TribeNpc ? Math.max(0, MAX_CASH - stock.countItem(Minerals.GOLD_COIN)) : Integer.MAX_VALUE;
        for (int i = 0; i < give.getContainerSize(); i++) {
            var payment = give.getItem(i);
            int stored = payment.getCount();
            if (payment.is(Minerals.GOLD_COIN)) {
                // The trader spends any surplus after the exchange succeeds.
                stored = Math.min(stored, cashRoom);
                cashRoom -= stored;
            }
            var destination=reserve!=null && !PiglinMarket.candidates().contains(payment.getItem()) ? reserve : stock;
            if (!MaterialPouch.insert(destination, payment.copyWithCount(stored))) return 5;
        }
        for(int i=0;i<take.getContainerSize();i++){var item=take.getItem(i).copy();MaterialPouch.insert(inventory,item);if(!MaterialPouch.insert(pouch,item))return 5;}
        int fake=0;for(int i=0;i<give.getContainerSize();i++)if(give.getItem(i).is(Minerals.COUNTERFEIT_GOLD_COIN))fake+=give.getItem(i).getCount();
        if(fake>0&&random.getAsDouble()<TribeData.get().detection()){
            npc.caught(player);player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("primitive.trade.caught"));return 3;
        }
        for(int i=0;i<36;i++)player.getInventory().setItem(i,inventory.getItem(i));for(int i=0;i<pouch.getContainerSize();i++)MaterialPouch.get(player).setItem(i,pouch.getItem(i));for(int i=0;i<stock.getContainerSize();i++)liveStock.setItem(i,stock.getItem(i));
        if (savings!=null) for(int i=0;i<reserve.getContainerSize();i++)savings.setItem(i,reserve.getItem(i));
        dev.primitivesurvival.tutorial.TutorialRooms.exchanged(player,npc);
        for(int i=0;i<give.getContainerSize();i++)give.setItem(i,ItemStack.EMPTY);for(int i=0;i<take.getContainerSize();i++)take.setItem(i,ItemStack.EMPTY);
        player.getInventory().setChanged();MaterialPouch.get(player).setChanged();liveStock.setChanged();npc.sold(player);return 6;
    }
}
