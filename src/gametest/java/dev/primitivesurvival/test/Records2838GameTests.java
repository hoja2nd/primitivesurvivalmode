package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.records.*;
import dev.primitivesurvival.tribes.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.brewing.BrewingItems;
import dev.primitivesurvival.metallurgy.Minerals;
import java.util.*;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.*;
public final class Records2838GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    static ItemStack text(String value){var s=new ItemStack(ClayTablets.ITEM);s.set(DataComponents.WRITABLE_BOOK_CONTENT,new WritableBookContent(List.of(Filterable.passThrough(value))));return s;}
    @GameTest public void claySquaresTranslateAndFiringPreservesAllNativeBookData(GameTestHelper h){
        var p=Revision2836GameTests.player(h);for(int anchor:new int[]{0,1,3,4}){var grid=p.inventoryMenu.getCraftSlots();grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);for(int offset:new int[]{0,1,3,4})grid.setItem(anchor+offset,new ItemStack(Items.CLAY_BALL));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,"primitive_survival:records/clay_tablet",1,Map.of(),false).equals("crafted:1"),"Each translated2x2 hand layout crafts one tablet");check(h,ClayTablets.is(p.inventoryMenu.getCarried())&&grid.isEmpty(),"Four separate clay units consumed");}
        var source=text("A record\n두 번째 줄");source.set(DataComponents.CUSTOM_NAME,Component.literal("my tablet"));ClayTablets.refresh(source,h.getLevel());long started=ClayTablets.state(source).started();ClayTablets.refresh(source,h.getLevel());check(h,started==ClayTablets.state(source).started()&&!ClayTablets.locked(source,h.getLevel()),"First text starts once, later edits never reset drying");var fired=ClayTablets.fire(source);check(h,ClayTablets.locked(fired,h.getLevel())&&fired.get(DataComponents.WRITABLE_BOOK_CONTENT).equals(source.get(DataComponents.WRITABLE_BOOK_CONTENT))&&fired.getHoverName().equals(source.getHoverName()),"Firing locks without losing pages or custom name");check(h,ClayTablets.fire(fired).isEmpty(),"Already fired input is rejected");var grid=new SimpleContainer(9);grid.setItem(4,source);var row=RecipeCatalog.all().get("primitive_survival:records/fire_tablet_small_hearth");check(h,ItemStack.matches(RecipeCatalog.output(row,grid),fired),"Actual recipe output preserves text instead of a fresh blank item");p.discard();h.succeed();
    }
    @GameTest public void bothRealHearthsFireWrittenTabletsAndRejectRefiring(GameTestHelper h){
        for(int kind:new int[]{dev.primitivesurvival.metallurgy.Facilities.SMALL,dev.primitivesurvival.metallurgy.Facilities.LARGE}){var at=h.absolutePos(new BlockPos(kind*4+1,180,1));var w=h.getLevel();w.setBlock(at,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[kind].defaultBlockState(),3);var hearth=(dev.primitivesurvival.metallurgy.FacilityBlockEntity)w.getBlockEntity(at);hearth.setItem(10,new ItemStack(ModItems.EMBER));hearth.setItem(11,new ItemStack(Items.CHARCOAL,8));var tablet=text("fired in the actual hearth");tablet.set(DataComponents.CUSTOM_NAME,Component.literal("preserved"));hearth.setItem(4,tablet);for(int i=0;i<200;i++)dev.primitivesurvival.metallurgy.FacilityBlockEntity.tick(w,at,hearth.getBlockState(),hearth);check(h,ItemStack.matches(hearth.getItem(9),ClayTablets.fire(tablet))&&hearth.getItem(4).isEmpty(),"Actual200 heated ticks preserve pages/name and fire one item in either hearth");var fired=hearth.removeItem(9,1);hearth.setItem(4,fired);for(int i=0;i<220;i++)dev.primitivesurvival.metallurgy.FacilityBlockEntity.tick(w,at,hearth.getBlockState(),hearth);check(h,ItemStack.matches(hearth.getItem(4),fired)&&hearth.getItem(9).isEmpty(),"Refiring never consumes or blanks a fired tablet");}h.succeed();
    }
    @GameTest(maxTicks=100) public void nativeBookPacketsWriteWetTabletsAndCannotSignOrEditDryOnes(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);new io.netty.channel.embedded.EmbeddedChannel(connection);p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),connection,p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.getInventory().setSelectedSlot(0);p.getInventory().setItem(0,new ItemStack(ClayTablets.ITEM));p.connection.handleEditBook(new ServerboundEditBookPacket(0,List.of("first inscription"),Optional.of("forbidden sign")));
        h.runAfterDelay(10,()->{var s=p.getMainHandItem();check(h,ClayTablets.is(s)&&ClayTablets.written(s)&&!s.has(DataComponents.WRITTEN_BOOK_CONTENT),"Native filtered packet writes clay and never transmutes it to a signed book");long start=ClayTablets.state(s).started();p.connection.handleEditBook(new ServerboundEditBookPacket(0,List.of("second inscription"),Optional.empty()));h.runAfterDelay(10,()->{check(h,p.getMainHandItem().get(DataComponents.WRITABLE_BOOK_CONTENT).getPages(false).findFirst().orElse("").equals("second inscription")&&ClayTablets.state(p.getMainHandItem()).started()==start,"Second text commits without resetting deadline");var dry=p.getMainHandItem();dry.set(ModComponents.TABLET_STATE,new TabletState(h.getLevel().getServer().overworld().getGameTime()-1,1,false,false));var before=dry.copy();p.connection.handleEditBook(new ServerboundEditBookPacket(0,List.of("illicit dry edit"),Optional.empty()));h.runAfterDelay(5,()->{check(h,ItemStack.matches(before,p.getMainHandItem()),"Authoritative dried input rejects edits");p.getInventory().setItem(0,ClayTablets.fire(dry));var fired=p.getMainHandItem().copy();p.connection.handleEditBook(new ServerboundEditBookPacket(0,List.of("illicit fired edit"),Optional.empty()));h.runAfterDelay(5,()->{check(h,ItemStack.matches(fired,p.getMainHandItem()),"Fired input rejects edits too");p.discard();h.succeed();});});});});
    }
    @GameTest public void allShelfWoodsRequireSixMatchingPlanksAndTwoNails(GameTestHelper h){
        var p=Revision2836GameTests.player(h);for(String wood:RecordShelves.WOODS){var grid=p.inventoryMenu.getCraftSlots();grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);for(int slot:new int[]{1,3,5,6,7,8})grid.setItem(slot,new ItemStack(RecipeCatalog.item(RecordShelves.plank(wood))));for(int slot:new int[]{0,2})grid.setItem(slot,new ItemStack(ModItems.METAL_NAIL));HandCrafting.refresh(p);String id="primitive_survival:records/"+wood+"_record_shelf";if(wood.equals("pale_oak")){check(h,!RecipeCatalog.all().containsKey(id)&&p.inventoryMenu.getResultSlot().getItem().isEmpty(),"Pale oak no longer makes a record shelf");continue;}check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1"),"Every remaining plank family crafts with exact costs: "+wood);check(h,p.inventoryMenu.getCarried().is(RecordShelves.BLOCKS.get(wood).asItem())&&grid.isEmpty(),"Correct wood output and no surplus input: "+wood);}
        var grid=p.inventoryMenu.getCraftSlots();grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);for(int slot:new int[]{1,3,5,6,7,8})grid.setItem(slot,new ItemStack(slot==8?Items.BIRCH_PLANKS:Items.OAK_PLANKS));for(int slot:new int[]{0,2})grid.setItem(slot,new ItemStack(ModItems.METAL_NAIL));HandCrafting.refresh(p);check(h,!HandCrafting.craft(p,"primitive_survival:records/oak_record_shelf",1,Map.of(),false).startsWith("crafted:"),"Mixed woods cannot produce a shelf");
        var book=RecipeCatalog.bookRow("primitive_survival:records/oak_record_shelf","primitive_survival:records/oak_record_shelf");var shown=new HashSet<String>();for(int tick=0;tick<280;tick+=20){String result=RecipeBookPresentation.resultItem(book,tick);shown.add(result);for(int slot:new int[]{1,3,5,6,7,8}){String material=RecipeBookPresentation.ingredientItem(book,slot,tick);String wood=material.split(":",2)[1].replace("_planks","");check(h,result.equals("primitive_survival:"+wood+"_record_shelf"),"Six matching planks and the displayed result always cycle together");}}check(h,shown.size()==14,"All fourteen obtainable plank types cycle through one shelf card");
        var entries=CreativeCatalog.entries();for(var e:dev.primitivesurvival.world.LogTroughs.BY_LOG.entrySet())check(h,entries.stream().anyMatch(s->s.is(e.getValue().asItem()))==dev.primitivesurvival.world.SurvivalWoods.visible(e.getValue().asItem()),"Only obtainable trough woods are visible");for(String wood:RecordShelves.WOODS)check(h,entries.stream().anyMatch(s->s.is(RecordShelves.BLOCKS.get(wood).asItem()))==dev.primitivesurvival.world.SurvivalWoods.obtainable(wood),"Unavailable shelves remain registered but hidden");p.discard();h.succeed();
    }
    @GameTest public void nativeSixSlotInteractionsSaveTextsAndSendOnlyCompactColors(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(1,180,1));w.setBlock(at,RecordShelves.BLOCKS.get("spruce").defaultBlockState(),3);var shelf=(ChiseledBookShelfBlockEntity)w.getBlockEntity(at);var p=Revision2836GameTests.player(h);p.setPos(Vec3.atCenterOf(at).add(0,0,-2));check(h,!shelf.acceptsItemType(new ItemStack(Items.WRITTEN_BOOK))&&!shelf.acceptsItemType(text("still wet")),"Native book and wet clay cannot be inserted");
        for(int i=0;i<6;i++){var s=ClayTablets.fire(text("private page "+i));s.set(DataComponents.CUSTOM_NAME,Component.literal("record "+i));p.setItemInHand(InteractionHand.MAIN_HAND,s);double x=(i%3==0?.8:i%3==1?.5:.2);var hit=new BlockHitResult(new Vec3(at.getX()+x,at.getY()+(i<3?.75:.25),at.getZ()),Direction.NORTH,at,false);var result=w.getBlockState(at).useItemOn(s,w,p,InteractionHand.MAIN_HAND,hit);check(h,result.consumesAction()&&shelf.getItem(i).getHoverName().getString().equals("record "+i),"Native front click fills the correct slot and consumes one: "+i);}
        check(h,RecordShelves.display(shelf)==149796,"Six fired written slots have the expected compact3bit color encoding");var tag=shelf.getUpdateTag(w.registryAccess());check(h,tag.size()==1&&tag.contains("PrimitiveTabletDisplay")&&!tag.contains("Items"),"Client display snapshot never broadcasts private full text");var saved=shelf.saveWithFullMetadata(w.registryAccess());var copy=(ChiseledBookShelfBlockEntity)BlockEntity.loadStatic(at,shelf.getBlockState(),saved,w.registryAccess());copy.setLevel(w);for(int i=0;i<6;i++)check(h,ItemStack.matches(shelf.getItem(i),copy.getItem(i)),"Native disk roundtrip retains text/name per slot");check(h,shelf.getLastInteractedSlot()==5,"Native comparator last-slot6 retained");var taken=shelf.removeItem(2,1);check(h,ClayTablets.written(taken)&&shelf.getItem(2).isEmpty()&&!w.getBlockState(at).getValue(ChiseledBookShelfBlock.SLOT_2_OCCUPIED),"Native removal retains content and clears occupancy");w.destroyBlock(at,true);var drops=w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(at).inflate(3));check(h,drops.stream().filter(e->ClayTablets.is(e.getItem())).mapToInt(e->e.getItem().getCount()).sum()==5&&drops.stream().anyMatch(e->e.getItem().is(RecordShelves.BLOCKS.get("spruce").asItem())),"Breaking a shelf drops its five remaining records and the block without losing contents");p.discard();h.succeed();
    }
    @GameTest public void palePeopleAreFixedBaldHumansAtNativeIllagerHeightWithStableEyes(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var colors=new HashSet<Boolean>();for(int i=0;i<10;i++){var npc=Tribes.TYPES.get("pale_tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);npc.setUUID(new UUID(2838,i));npc.setNoAi(true);npc.setPos(h.absoluteVec(new Vec3(1,180,2)));h.getLevel().addFreshEntity(npc);npc.configure(new UUID(38,i),"river",npc.blockPosition(),i%2==0);npc.prepareEquipment();check(h,npc.pale()&&!npc.barbarian()&&npc.culture().equals("pale")&&npc.appearance().hairstyle()==0&&npc.appearance().beard()==0,"Pale identity is fixed and cannot join another culture");check(h,npc.getDimensions(Pose.STANDING).height()==EntityTypes.VINDICATOR.getDimensions().height()&&npc.tradeAllowed(p)&&npc.getTarget()==null,"Native1.95 height, neutral trade, normal finite human loadout");colors.add(npc.blueEyes());var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess());npc.saveWithoutId(saved);var copy=Tribes.TYPES.get("pale_tribesman").create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved.buildResult()));check(h,copy.blueEyes()==npc.blueEyes()&&copy.culture().equals("pale"),"Eye choice and single culture survive entity save");npc.discard();copy.discard();}check(h,colors.size()==2,"Both green and blue occur");p.discard();h.succeed();
    }
    @GameTest public void paleDeathPreservesHumanInventoryAndOriginalEyeVariant(GameTestHelper h){
        var w=h.getLevel();var npc=Tribes.TYPES.get("pale_tribesman").create(w,EntitySpawnReason.COMMAND);npc.setUUID(new UUID(2838,10));npc.setNoAi(true);npc.setPos(h.absoluteVec(new Vec3(1,180,2)));w.addFreshEntity(npc);npc.prepareEquipment();npc.stock().clearContent();npc.stock().setItem(0,new ItemStack(dev.primitivesurvival.metallurgy.Minerals.GOLD_COIN,7));var helmet=dev.primitivesurvival.equipment.HelmetHorns.finish(new ItemStack(Items.IRON_HELMET),"deer");npc.setItemSlot(EquipmentSlot.HEAD,helmet.copy());boolean blue=npc.blueEyes();npc.hurtServer(w,npc.damageSources().genericKill(),1000);var bodies=w.getEntitiesOfClass(dev.primitivesurvival.carcass.CarcassEntity.class,npc.getBoundingBox().inflate(4),body->npc.getUUID().equals(body.source()));check(h,bodies.size()==1,"A real pale death creates exactly one human corpse");var body=bodies.getFirst();check(h,body.humanoid()&&body.getContainerSize()==36&&ItemStack.matches(body.getItem(4),helmet)&&body.getItem(1).getCount()==7,"Human corpse retains armor ornament and finite stock");check(h,body.clientVisual() instanceof TribeNpc visual&&visual.pale()&&visual.blueEyes()==blue,"Corpse appearance keeps original fixed skin and chosen eye variant");var copy=Mercenary288Cases.reload(body);check(h,copy.getContainerSize()==36&&copy.clientVisual() instanceof TribeNpc visual&&visual.blueEyes()==blue,"Corpse save roundtrip preserves inventory and eye variant");copy.discard();body.discard();h.succeed();
    }
    @GameTest public void paleSettlementBlueprintHasArchiveLaboratoryAndNoActiveMagic(GameTestHelper h){
        for(String biome:List.of("taiga","snowy_taiga","old_growth_pine_taiga","old_growth_spruce_taiga","grove"))check(h,CampStructure.culture(biome,1).equals("pale")&&CampStructure.culture(biome,5).equals("neanderthal"),"Only new human spruce sites change culture, old barbarian candidate rule retained");var plan=new CampPlan(h.absolutePos(new BlockPos(16000,180,16000)),"pale",42,false);check(h,plan.buildings.stream().anyMatch(b->b.use().equals("archive"))&&plan.buildings.stream().anyMatch(b->b.use().equals("laboratory")),"Both purpose-built buildings exist");var states=plan.blocks().values();check(h,states.stream().anyMatch(s->s.is(Blocks.SPRUCE_LOG))&&states.stream().anyMatch(s->s.is(Blocks.COBBLESTONE))&&states.stream().anyMatch(s->s.is(Blocks.SPRUCE_FENCE_GATE))&&states.stream().noneMatch(s->s.is(Blocks.OAK_FENCE)),"Spruce and stone houses and pen");check(h,states.stream().anyMatch(s->s.is(dev.primitivesurvival.metallurgy.Distiller.BLOCK))&&states.stream().anyMatch(s->s.is(dev.primitivesurvival.brewing.Brewing.STILL))&&states.stream().anyMatch(s->s.is(PaleRecords.TABLE))&&states.stream().anyMatch(s->s.is(dev.primitivesurvival.world.Geology.ROCKS.get("obsidian")))&&states.stream().noneMatch(s->s.is(Blocks.NETHER_PORTAL)||s.is(Blocks.ENCHANTING_TABLE)),"Two distillers, inert obsidian base and empty frame; no working enchantment or portal");
        var at=h.absolutePos(new BlockPos(1,180,1));h.getLevel().setBlock(at,RecordShelves.BLOCKS.get("spruce").defaultBlockState(),3);var shelf=(ChiseledBookShelfBlockEntity)h.getLevel().getBlockEntity(at);PaleRecords.archive(shelf,plan.seed);for(int i=0;i<6;i++)check(h,ClayTablets.locked(shelf.getItem(i),h.getLevel())&&ClayTablets.state(shelf.getItem(i)).glyphs()&&ClayTablets.written(shelf.getItem(i)),"Archive is populated with locked unique glyph records");h.succeed();
    }

    static Map<Item, Integer> treasureLimits() {
        return Map.of(Items.EMERALD, 3, Items.GOLD_INGOT, 3, Minerals.GOLD_COIN, 9, Minerals.MERCURY_BOTTLE, 3,
            BrewingItems.SPIRIT, 3, Minerals.ROUGH_RUBY, 2, Minerals.ROUGH_SAPPHIRE, 2, Minerals.ROUGH_GARNET, 2,
            Minerals.ROUGH_OPAL, 2, Items.DIAMOND, 1);
    }

    static List<ItemStack> chestStacks(Container chest) {
        return IntStream.range(0, chest.getContainerSize()).mapToObj(chest::getItem).filter(stack -> !stack.isEmpty()).toList();
    }

    @GameTest public void portalTreasuresAreSeededAndDrawDistinctValuables(GameTestHelper h) {
        var random = new Random(2877);
        var limits = treasureLimits();
        var seen = new HashSet<Item>();
        var combinations = new HashSet<Set<Item>>();
        for (int i = 0; i < 128; i++) {
            long seed = random.nextLong();
            var chest = new SimpleContainer(27);
            var sameSeed = new SimpleContainer(27);
            PaleRecords.laboratory(chest, seed);
            PaleRecords.laboratory(sameSeed, seed);
            var types = new HashSet<Item>();
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                var stack = chest.getItem(slot);
                check(h, ItemStack.matches(stack, sameSeed.getItem(slot)), "The same seed gives the same item, quantity and slot");
                if (stack.isEmpty()) continue;
                check(h, types.add(stack.getItem()), "Valuable types are drawn without duplicates");
                check(h, stack.getCount() <= limits.getOrDefault(stack.getItem(), 0), "Only valuables and their intended amounts are seeded");
            }
            check(h, types.size() >= 3 && types.size() <= 5, "Three to five different valuables in each chest");
            seen.addAll(types);
            combinations.add(Set.copyOf(types));
        }
        check(h, seen.equals(limits.keySet()) && combinations.size() > 50, "All ten valuables occur with many different selections");
        h.succeed();
    }

    @GameTest public void generatedPortalChestHasOnlyTreasuresAndIsNotRefilled(GameTestHelper h) {
        var level = h.getLevel();
        var plan = new CampPlan(h.absolutePos(new BlockPos(1, 206, 1)), "pale", 2877, false);
        var at = plan.sites().places().get("laboratory_goods").getFirst();
        check(h, plan.richStorage && plan.organizedStorage && !plan.sites().places().get("stock").contains(at),
            "The modern portal room chest is distinct from the village's supply storage");
        var box = new BoundingBox(at.getX(), at.getY(), at.getZ(), at.getX(), at.getY(), at.getZ());
        var chunk = level.getChunkAt(at).getPos();
        var piece = new CampPiece(plan);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(2877), box, chunk, at);
        var chest = (ChestBlockEntity) level.getBlockEntity(at);
        var stacks = chestStacks(chest);
        var limits = treasureLimits();
        check(h, stacks.size() >= 3 && stacks.size() <= 5 && stacks.stream().allMatch(s -> limits.containsKey(s.getItem())),
            "The real modern structure seeds only the treasury pool");
        chest.clearContent();
        chest.setItem(4, new ItemStack(Items.WHEAT, 2));
        var context = StructurePieceSerializationContext.fromLevel(level);
        new CampPiece(context, piece.createTag(context)).postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
            RandomSource.create(2877), box, chunk, at);
        check(h, chestStacks(chest).size() == 1
            && chest.getItem(4).is(Items.WHEAT) && chest.getItem(4).getCount() == 2, "Reprocessing a saved piece keeps player inventory edits");
        h.succeed();
    }
}
