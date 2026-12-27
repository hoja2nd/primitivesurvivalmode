package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.records.ClayTablets;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

public final class RecipeLessons2867GameTests {
    private static final String BOW = "primitive_survival:archery/horn_bow";
    private static final String REFINE = "primitive_survival:meteoric_iron/refine";

    private static void check(GameTestHelper h, boolean condition, String reason) {
        h.assertTrue(condition, Component.literal(reason));
    }

    private static TradeMenu trade(ServerPlayer player, TribeNpc npc) {
        var menu = new TradeMenu(1,player.getInventory(),npc);
        player.containerMenu=menu;
        return menu;
    }

    private static ItemStack tablet(ServerPlayer player, RecipeLessons lesson) {
        return player.getInventory().getNonEquipmentItems().stream().filter(stack->RecipeLessons.onTablet(stack)==lesson)
            .findFirst().orElseThrow();
    }

    private static int stockSlot(TradeMenu menu, RecipeLessons lesson) {
        return IntStream.range(TradeMenu.NPC_START,TradeMenu.GIVE_START)
            .filter(i->RecipeLessons.onTablet(menu.getSlot(i).getItem())==lesson).findFirst().orElse(-1);
    }

    private static void read(ServerPlayer player, InteractionHand hand) {
        player.getItemInHand(hand).use(player.level(),player,hand);
    }

    @GameTest
    public void recipeTabletMustBeReadAndCanTeachTwoPlayers(GameTestHelper h) {
        var player=Molar2812GameTests.player(h);
        var other=Molar2812GameTests.player(h);
        var known=RecipeKnowledge.known(player);
        check(h,RecipeCatalog.all().keySet().stream().filter(id->RecipeLessons.required(id)!=null).noneMatch(known::contains)
            && known.contains("primitive_survival:archery/longbow"),"Only the paid recipe groups are absent");
        String sharpen="primitive_survival:sharpening/primitive_survival/iron_knife";
        var bookRow=dev.primitivesurvival.tutorial.TutorialRooms.bookRow(player,sharpen,sharpen);
        check(h,!bookRow.toString().contains("meteoric"),"Ordinary sharpening's synchronized cycle cannot expose meteoric variants");
        var grid=player.inventoryMenu.getCraftSlots();
        grid.setItem(1,new ItemStack(Archery.HORN));
        grid.setItem(7,new ItemStack(Archery.HORN));
        grid.setItem(4,new ItemStack(ModItems.RESIN));
        grid.setItem(3,new ItemStack(ModItems.ROPE));
        ((SelectedRecipe)player.inventoryMenu).primitive$select(BOW);
        HandCrafting.refresh(player);
        check(h,player.inventoryMenu.getResultSlot().getItem().isEmpty()&&
            !HandCrafting.craft(player,BOW,1,Map.of(),false).equals("crafted:1"),"Manual grid and stale selection cannot make the locked bow");
        var seller=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);
        seller.setUUID(new UUID(0,28670));
        seller.setPos(player.position().add(1,0,0));
        seller.configure(UUID.randomUUID(),"woodland",seller.blockPosition(),false);
        seller.setNoAi(true);
        var menu=trade(player,seller);
        int slot=stockSlot(menu,RecipeLessons.HORN_BOW);
        check(h,menu.slots.size()==TradeMenu.END&&slot>=0&&stockSlot(menu,RecipeLessons.LANTERN)>=0&&stockSlot(menu,RecipeLessons.METEORIC_IRON)<0,
            "Ordinary stock has the bow and lantern tablets in regular slots");
        var original=menu.getSlot(slot).getItem().copy();
        menu.quickMoveStack(player,slot);
        check(h,ItemStack.matches(original,menu.take.getItem(0))&&!menu.getSlot(slot).hasItem(),"Taking a tablet uses the same finite escrow as other stock");
        int goldBefore=seller.stock().countItem(Minerals.GOLD_COIN);
        player.setAttached(MolarReputation.TYPE,128L);
        menu.give.setItem(0,new ItemStack(Minerals.GOLD_COIN,7));
        check(h,!menu.clickMenuButton(player,0)&&menu.give.getItem(0).getCount()==7&&!RecipeKnowledge.known(player).contains(BOW),
            "Underpayment does not collect money or teach the recipe");
        var pouch=MaterialPouch.get(player);
        for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        for(int i=0;i<pouch.getContainerSize();i++)pouch.setItem(i,new ItemStack(Items.COBBLESTONE,64));
        menu.give.setItem(0,new ItemStack(Minerals.GOLD_COIN,8));
        h.runAfterDelay(5,()->{
            check(h,!menu.clickMenuButton(player,0)&&menu.status()==5&&menu.give.getItem(0).getCount()==8&&
                seller.stock().countItem(Minerals.GOLD_COIN)==goldBefore&&ItemStack.matches(menu.take.getItem(0),original)&&
                !RecipeKnowledge.known(player).contains(BOW),"A tablet with no destination preserves both escrow trays");
            player.getInventory().setItem(0,ItemStack.EMPTY);
        });
        h.runAfterDelay(10,()->{
            menu.give.setItem(0,new ItemStack(Minerals.GOLD_COIN,8));
            check(h,menu.clickMenuButton(player,0)&&menu.give.isEmpty()&&menu.take.isEmpty()&&
                seller.stock().countItem(Minerals.GOLD_COIN)==goldBefore+8&&!RecipeKnowledge.known(player).contains(BOW),
                "Successful barter delivers a tablet while the recipe remains locked");
            check(h,Mercenary288Cases.save(seller).getLongOr("PrimitiveMarketRefreshAt",0)==h.getLevel().getGameTime()+CampMarket.STOCK_IDLE_TICKS,
                "Successful barter moves the saved idle deadline");
            HandCrafting.refresh(player);
            check(h,player.inventoryMenu.getResultSlot().getItem().isEmpty(),"The same grid stays locked after purchase");
            var purchased=tablet(player,RecipeLessons.HORN_BOW);
            check(h,ClayTablets.is(purchased)&&ClayTablets.written(purchased)&&ClayTablets.locked(purchased,h.getLevel()),"Purchased tablet uses the fired glyph record");
            read(player,InteractionHand.MAIN_HAND);
            HandCrafting.refresh(player);
            check(h,RecipeKnowledge.known(player).contains(BOW)&&!RecipeKnowledge.known(other).contains(BOW)&&
                player.inventoryMenu.getResultSlot().getItem().is(Archery.HORN_BOW),"The initial read unlocks only the reader");
            var encoded=Mercenary288Cases.save(player);
            var loaded=Molar2812GameTests.player(h);
            loaded.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),encoded));
            check(h,RecipeKnowledge.known(loaded).contains(BOW)&&ItemStack.matches(tablet(loaded,RecipeLessons.HORN_BOW),purchased),
                "Player data round-trip keeps knowledge and the reusable tablet");
            // Transfer the same stack reference to a second inventory, then use it in the other hand.
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            other.setItemInHand(InteractionHand.OFF_HAND,purchased);
            check(h,!RecipeKnowledge.known(other).contains(BOW),"Transfer alone does not teach");
            read(other,InteractionHand.OFF_HAND);
            read(other,InteractionHand.OFF_HAND);
            check(h,RecipeKnowledge.known(other).contains(BOW)&&other.getOffhandItem()==purchased&&purchased.getCount()==1,
                "The second reader also learns from the same intact tablet");
            seller.discard();
            h.succeed();
        });
    }

    @GameTest
    public void paleTribeTeachesMeteoricForgingAndKeepsExactReputationPrices(GameTestHelper h) {
        var player=Molar2812GameTests.player(h);
        var at=h.absolutePos(new BlockPos(2,3,2));
        player.setPos(Vec3.atCenterOf(at));
        var world=h.getLevel();
        world.setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);
        var hearth=(FacilityBlockEntity)world.getBlockEntity(at);
        hearth.bind(player);
        player.containerMenu=new dev.primitivesurvival.metallurgy.FacilityMenu(1,player.getInventory(),hearth);
        player.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
        player.getInventory().setItem(1,new ItemStack(Items.IRON_AXE));
        var raw=RecipeCatalog.item("primitive_survival:meteoric_iron");
        hearth.setItem(4,new ItemStack(raw));
        hearth.setItem(10,new ItemStack(ModItems.EMBER));
        hearth.setItem(11,new ItemStack(Items.CHARCOAL,4));
        hearth.selected=REFINE;
        for(int i=0;i<410;i++)FacilityBlockEntity.tick(world,at,hearth.getBlockState(),hearth);
        check(h,hearth.getItem(9).isEmpty()&&hearth.getItem(4).is(raw)&&
            FacilityCrafting.select(player,new FacilityMenu(2,player.getInventory(),hearth),REFINE).equals("locked_recipe"),
            "Locked furnace recipe cannot complete from either a grid or a book request");
        var seller=Tribes.TYPES.get("pale_tribesman").create(world,EntitySpawnReason.COMMAND);
        seller.setUUID(new UUID(0,28675));
        seller.setPos(player.position().add(1,0,0));
        seller.configure(UUID.randomUUID(),"pale",seller.blockPosition(),false);
        var menu=trade(player,seller);
        int slot=stockSlot(menu,RecipeLessons.METEORIC_IRON);
        check(h,slot>=0&&stockSlot(menu,RecipeLessons.HORN_BOW)<0,"Pale NPC stocks the meteoric tablet alongside ordinary goods");
        var gem=new ItemStack(Minerals.ROUGH_RUBY);
        for(long count:new long[]{128,129,1000}){
            player.setAttached(MolarReputation.TYPE,count);
            check(h,CampMarket.value(seller,gem,false,player)==12&&CampMarket.value(seller,gem,true,player)==12,
                "Pale buy and sell prices remain exactly base starting at 128");
        }
        menu.quickMoveStack(player,slot);
        menu.give.setItem(0,new ItemStack(Minerals.GOLD_COIN,24));
        check(h,menu.clickMenuButton(player,0)&&!RecipeKnowledge.known(player).contains(REFINE),"Buying the pale tablet does not grant furnace access");
        var purchased=tablet(player,RecipeLessons.METEORIC_IRON);
        player.setItemInHand(InteractionHand.OFF_HAND,purchased.copy());
        read(player,InteractionHand.OFF_HAND);
        check(h,RecipeKnowledge.known(player).contains(REFINE),"Reading the pale tablet grants furnace access");
        player.containerMenu=new FacilityMenu(3,player.getInventory(),hearth);
        for(int i=0;i<410;i++)FacilityBlockEntity.tick(world,at,hearth.getBlockState(),hearth);
        check(h,hearth.getItem(9).is(RecipeCatalog.item("primitive_survival:meteoric_iron_chunk"))&&hearth.getItem(9).getCount()==16,
            "The same hearth and ingredients work after the trade");
        seller.discard();
        h.succeed();
    }

    @GameTest
    public void recipeTabletsAreLimitedToSomeSellersInEachTribe(GameTestHelper h) {
        for (String type : java.util.List.of("tribesman", "pale_tribesman")) {
            int sellers=0;
            for (int index=100; index<110; index++) {
                var npc=Tribes.TYPES.get(type).create(h.getLevel(),EntitySpawnReason.COMMAND);
                npc.setUUID(new UUID(0,index));
                npc.configure(UUID.randomUUID(),npc.pale()?"pale":"woodland",h.absolutePos(BlockPos.ZERO),false);
                var stock=npc.stock();
                long tablets=IntStream.range(0,stock.getContainerSize()).mapToObj(stock::getItem)
                    .filter(stack->RecipeLessons.onTablet(stack)!=null).count();
                if (tablets>0) {
                    sellers++;
                    check(h,tablets==(npc.pale() && index%20!=0 ? 1 : 2),"Rare sellers carry only their tribe's recipe tablets");
                }
                var loaded=Mercenary288Cases.reload(npc);
                check(h,IntStream.range(0,stock.getContainerSize()).allMatch(i->ItemStack.matches(stock.getItem(i),loaded.stock().getItem(i))),
                    "A load does not reroll the seller or the counted ordinary stock");
                loaded.discard();
                npc.discard();
            }
            check(h,sellers==2,"Precisely two UUID buckets out of ten carry tablets for "+type);
        }
        h.succeed();
    }

    @GameTest
    public void recipeTabletsGiveNoResaleCreditToAnyTrader(GameTestHelper h) {
        var player=Molar2812GameTests.player(h);
        var world=h.getLevel();
        var ordinary=Mercenary288Cases.npc(world,false,player.getX()+1,player.getY(),player.getZ());
        var pale=Tribes.TYPES.get("pale_tribesman").create(world,EntitySpawnReason.COMMAND);
        var roaming=(RoamingTraderAccess)EntityTypes.WANDERING_TRADER.create(world,EntitySpawnReason.COMMAND);
        for(long molars:new long[]{0,128,1000}){
            player.setAttached(MolarReputation.TYPE,molars);
            for(var lesson:RecipeLessons.values()){
                var tablet=lesson.tablet();
                for(TradePartner partner:List.<TradePartner>of(ordinary,pale,roaming)){
                    check(h,CampMarket.value(partner,tablet,false,player)==0,"Recipe tablets give zero resale credit at every reputation");
                }
                if(molars>=128)check(h,CampMarket.value(ordinary,tablet,true,player)==lesson.price,
                    "The trader's original price still applies when the player buys a lesson");
            }
        }
        var menu=trade(player,ordinary);
        var tablet=RecipeLessons.METEORIC_IRON.tablet();
        menu.give.setItem(0,tablet.copy());
        menu.take.setItem(0,new ItemStack(Minerals.GOLD_COIN));
        check(h,!menu.clickMenuButton(player,0)&&menu.status()==2&&ItemStack.matches(menu.give.getItem(0),tablet)
            &&menu.take.getItem(0).is(Minerals.GOLD_COIN),"A tablet alone cannot be sold for even one coin");
        menu.removed(player);
        ordinary.discard();
        pale.discard();
        roaming.entity().discard();
        h.succeed();
    }

    @GameTest
    public void automaticIdleRestockWaitsForEscrowAndCapsCash(GameTestHelper h) {
        var player=Molar2812GameTests.player(h);
        var seller=Mercenary288Cases.npc(h.getLevel(),false,player.getX()+1,player.getY(),player.getZ());
        var stock=seller.stock();
        stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,4));
        stock.setItem(1,new ItemStack(Minerals.ROUGH_RUBY,20));
        stock.setItem(2,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,5));
        stock.setItem(3,new ItemStack(Items.TRIPWIRE_HOOK));
        stock.setItem(4,RecipeLessons.METEORIC_IRON.tablet());
        var weapon=seller.getMainHandItem().copy();
        var nbt=Mercenary288Cases.save(seller);
        nbt.putLong("PrimitiveMarketRefreshAt",h.getLevel().getGameTime()+3);
        seller.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),nbt));
        var menu=trade(player,seller);
        menu.quickMoveStack(player,TradeMenu.NPC_START+3);
        h.runAfterDelay(6,()->{
            check(h,stock.countItem(Minerals.GOLD_COIN)==4&&stock.countItem(Minerals.ROUGH_RUBY)==20&&
                menu.take.getItem(0).is(Items.TRIPWIRE_HOOK),"Elapsed time cannot liquidate an open negotiation or its escrow");
            menu.removed(player);
            seller.tick();
            check(h,stock.countItem(Minerals.GOLD_COIN)==64&&stock.countItem(Minerals.ROUGH_RUBY)==0&&
                stock.countItem(Minerals.COUNTERFEIT_GOLD_COIN)==0,"Idle refresh caps the payout from valuable goods");
            var goods=IntStream.range(2,stock.getContainerSize()).mapToObj(stock::getItem)
                .filter(stack->!stack.isEmpty()).map(ItemStack::getItem).distinct().count();
            var saved=Mercenary288Cases.save(seller);
            check(h,goods>=8&&ItemStack.matches(weapon,seller.getMainHandItem())&&
                !saved.contains("PrimitiveMarketCashReserve"),
                "The fresh goods are varied, equipment stays equipped, and excess cash is not saved");
            var reloaded=Mercenary288Cases.reload(seller);
            check(h,reloaded.stock().countItem(Minerals.GOLD_COIN)==64&&
                ItemStack.matches(reloaded.stock().getItem(0),stock.getItem(0))&&
                Mercenary288Cases.save(reloaded).getLongOr("PrimitiveMarketRefreshAt",0)>h.getLevel().getGameTime(),
                "Reload keeps the actual stock and upcoming idle deadline without a repeated refresh");
            reloaded.discard();
            seller.discard();
            h.succeed();
        });
    }

    @GameTest
    public void cashSpentAtEachRestockAndOldReserveDiscarded(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        var seller = Mercenary288Cases.npc(h.getLevel(),false,player.getX()+1,player.getY(),player.getZ());
        var stock = seller.stock();
        stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,20));
        stock.setItem(2,new ItemStack(Minerals.ROUGH_RUBY));
        stock.setItem(3,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,5));
        stock.setItem(4,RecipeLessons.METEORIC_IRON.tablet());
        refreshNow(h,seller,0);
        check(h,stock.countItem(Minerals.GOLD_COIN)==27,"Liquidation spends 5 of 20 coins and adds 12 for the ruby only");

        stock.clearContent();
        stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,27));
        refreshNow(h,seller,0);
        check(h,stock.countItem(Minerals.GOLD_COIN)==20,"Next restock spends seven from an odd balance, rounding the cost up");

        stock.clearContent();
        stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,50));
        stock.setItem(1,new ItemStack(Minerals.GOLD_COIN,45));
        var legacy = Mercenary288Cases.save(seller);
        legacy.putDouble("PrimitiveMarketCashReserve",1000);
        seller.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),legacy));
        check(h,stock.countItem(Minerals.GOLD_COIN)==64,"Loading old stock caps the sum across stacks");
        refreshNow(h,seller,1000);
        check(h,stock.countItem(Minerals.GOLD_COIN)==48,"Old saved overflow cannot replenish coins spent on restocking");
        seller.discard();
        h.succeed();
    }

    private static void refreshNow(GameTestHelper h, TribeNpc seller, double oldReserve) {
        var tag = Mercenary288Cases.save(seller);
        tag.putLong("PrimitiveMarketRefreshAt",h.getLevel().getGameTime());
        if (oldReserve > 0) tag.putDouble("PrimitiveMarketCashReserve",oldReserve);
        seller.load(TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));
        seller.stock();
    }

    @GameTest
    public void ordinaryAndPaleTradeStillCompletesAtTheCashCap(GameTestHelper h) {
        var player = Molar2812GameTests.player(h);
        player.setAttached(MolarReputation.TYPE,128L);
        for (String type : List.of("tribesman","pale_tribesman")) {
            var seller = Tribes.TYPES.get(type).create(h.getLevel(),EntitySpawnReason.COMMAND);
            seller.setPos(player.getX()+1,player.getY(),player.getZ());
            seller.setNoAi(true);
            h.getLevel().addFreshEntity(seller);
            var stock = seller.stock();
            stock.clearContent();
            stock.setItem(0,new ItemStack(Minerals.GOLD_COIN,63));
            stock.setItem(2,new ItemStack(ModItems.ROPE));
            player.getInventory().clearContent();
            player.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,2));

            var menu = trade(player,seller);
            menu.quickMoveStack(player,TradeMenu.inventorySlot(0));
            menu.quickMoveStack(player,TradeMenu.NPC_START+2);
            check(h,menu.status()==1&&menu.clickMenuButton(player,0),"Buying an item still works when payment exceeds the seller's cash limit");
            check(h,stock.countItem(Minerals.GOLD_COIN)==64&&player.getInventory().countItem(ModItems.ROPE)==1
                &&player.getInventory().countItem(Minerals.GOLD_COIN)==0&&menu.give.isEmpty()&&menu.take.isEmpty(),
                "The server delivers the good, charges the payment once and keeps only the allowed cash");
            menu.removed(player);
            seller.discard();
        }
        h.succeed();
    }
}
