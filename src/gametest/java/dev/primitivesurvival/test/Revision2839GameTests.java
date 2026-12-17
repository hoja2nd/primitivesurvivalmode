package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.records.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.phys.*;

public final class Revision2839GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    static TribeNpc pale(GameTestHelper h,BlockPos at){var n=Tribes.TYPES.get("pale_tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.setNoAi(true);n.setPos(Vec3.atBottomCenterOf(at));h.getLevel().addFreshEntity(n);return n;}
    static void floor(GameTestHelper h,BlockPos at,int radius){for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){h.getLevel().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);for(int y=0;y<=6;y++)h.getLevel().setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);}}
    static void rock(GameTestHelper h,BlockPos at){h.getLevel().setBlock(at,Blocks.MOSSY_COBBLESTONE.defaultBlockState(),2);h.getLevel().setBlock(at.above(),Blocks.MOSSY_COBBLESTONE.defaultBlockState(),2);}
    @GameTest public void nativeForestRockAfterStructureSpawnReproducesSuffocationAndPaleEscapesBeforeDamage(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,180,2));floor(h,at,6);var n=pale(h,at);
        var feature=w.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(MiscOverworldFeatures.FOREST_ROCK).value();
        for(int seed=0;seed<20&&!n.isInWall();seed++)feature.place(w,w.getChunkSource().getGenerator(),RandomSource.create(seed),at.above());
        check(h,n.isInWall(),"The actual native forest_rock feature embeds a previously spawned resident");
        var control=EntityTypes.VINDICATOR.create(w,EntitySpawnReason.COMMAND);control.setNoAi(true);control.setPos(n.position());w.addFreshEntity(control);float nativeHealth=control.getHealth();control.tick();check(h,control.getHealth()<nativeHealth,"Unmodified native 1.95-high body takes real suffocation damage in the same rock");control.discard();
        var before=new LinkedHashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();for(var p:BlockPos.betweenClosed(at.offset(-5,-1,-5),at.offset(5,6,5)))before.put(p.immutable(),w.getBlockState(p));
        var id=n.getUUID();var home=n.getHomePosition();var weapon=n.getMainHandItem().copy();n.setCustomName(Component.literal("preserved resident"));float health=n.getHealth();n.tick();
        check(h,w.noCollision(n)&&!n.isInWall()&&n.getHealth()==health,"Actual whole-body native collision is cleared before in-wall health damage, including NoAI");
        check(h,n.getUUID().equals(id)&&n.getHomePosition().equals(home)&&ItemStack.matches(weapon,n.getMainHandItem())&&n.getCustomName().getString().equals("preserved resident"),"Relocation preserves identity, home, finite equipment and custom name");
        check(h,before.entrySet().stream().allMatch(e->w.getBlockState(e.getKey()).equals(e.getValue())),"No boulder, floor or player block is removed");PrimitiveSurvival.LOGGER.info("REVISION2839_NATIVE_ROCK_REPRO nativeLost={} paleLost={} escaped={}",nativeHealth-control.getHealth(),health-n.getHealth(),n.position());n.discard();h.succeed();
    }
    @GameTest public void alreadySavedEmbeddedPaleRecoversAndRemainsHealthyNearRock(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,180,2));floor(h,at,6);var n=pale(h,at);rock(h,at);var saved=Mercenary288Cases.reload(n);n.discard();h.getLevel().addFreshEntity(saved);float health=saved.getHealth();saved.tick();var clear=saved.position();for(int i=0;i<30;i++)saved.tick();check(h,saved.getHealth()==health&&h.getLevel().noCollision(saved)&&saved.position().distanceToSqr(clear)<.01,"Saved NoAI occupant recovers once, then nearby valid standing never teleports");saved.discard();h.succeed();
    }
    @GameTest public void ordinarySolidWallsStillSuffocateAndClosedRockCageDoesNotGrantImmunity(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,180,2));floor(h,at,6);var n=pale(h,at);h.getLevel().setBlock(at.above(),Blocks.STONE.defaultBlockState(),2);float health=n.getHealth();n.tick();check(h,n.getHealth()<health&&n.isInWall(),"Ordinary walls retain native suffocation; no blanket immunity or collision reduction");n.discard();
        floor(h,at,6);for(var p:BlockPos.betweenClosed(at.offset(-5,-3,-5),at.offset(5,6,5)))h.getLevel().setBlock(p,Blocks.MOSSY_COBBLESTONE.defaultBlockState(),2);n=pale(h,at);health=n.getHealth();var original=n.position();n.tick();check(h,n.position().equals(original)&&n.getHealth()<health,"No bounded safe exit means native damage continues; no long-range escape or invulnerability");n.discard();h.succeed();
    }
    @GameTest public void escapeAvoidsFluidAndHazardousFloorAndDoesNotMoveNormalPeople(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,180,2));floor(h,at,6);rock(h,at);h.getLevel().setBlock(at.above(2),Blocks.MAGMA_BLOCK.defaultBlockState(),2);h.getLevel().setBlock(at.east(),Blocks.LAVA.defaultBlockState(),2);var n=pale(h,at);n.tick();var floor=BlockPos.containing(n.position()).below();check(h,!n.isInWall()&&!h.getLevel().getBlockState(floor).is(Blocks.MAGMA_BLOCK)&&!n.isInLava(),"Nearest otherwise clear magma/fluids are rejected");n.discard();var ordinary=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);ordinary.setNoAi(true);ordinary.setPos(Vec3.atBottomCenterOf(at));h.getLevel().addFreshEntity(ordinary);var original=ordinary.position();ordinary.tick();check(h,ordinary.position().equals(original),"Other cultures' existing physics and movement stay unchanged");ordinary.discard();h.succeed();
    }
    @GameTest public void everyPaleHasOneNativeIllagerVoiceFamilyAcrossEventsAndSaving(GameTestHelper h)throws Exception{
        var seen=EnumSet.noneOf(PaleVoice.class);var ambient=TribeNpc.class.getDeclaredMethod("getAmbientSound");var hurt=TribeNpc.class.getDeclaredMethod("getHurtSound",net.minecraft.world.damagesource.DamageSource.class);var death=TribeNpc.class.getDeclaredMethod("getDeathSound");ambient.setAccessible(true);hurt.setAccessible(true);death.setAccessible(true);
        for(int i=0;i<16;i++){var n=pale(h,h.absolutePos(new BlockPos(2,180,2)));n.setUUID(new UUID(i,2839));var voice=n.paleVoice();seen.add(voice);for(int event=0;event<4;event++)check(h,ambient.invoke(n)==voice.ambient&&hurt.invoke(n,n.damageSources().generic())==voice.hurt&&death.invoke(n)==voice.death,"Ambient, injury and death always use one native illager species");var copy=Mercenary288Cases.reload(n);check(h,copy.paleVoice()==voice,"Native UUID save/load preserves the assigned voice without rerolling");copy.discard();n.discard();}check(h,seen.size()==4,"All four native illager voice sets can be chosen");h.succeed();
    }
    @GameTest public void snowyPlainsAddsOnePaleBiomeAndPaleBuildingsHaveNoColoredWool(GameTestHelper h){
        for(String biome:List.of("taiga","snowy_taiga","old_growth_pine_taiga","old_growth_spruce_taiga","grove","snowy_plains")){check(h,CampStructure.culture(biome,1).equals("pale"),"Human pale camp routing: "+biome);check(h,CampStructure.culture(biome,5).equals("neanderthal"),"Original barbarian candidate rule remains");}
        check(h,CampStructure.culture("plains",1).equals("steppe")&&CampStructure.culture("snowy_beach",1).equals("river")&&CampStructure.culture("snowy_slopes",1).equals("arid"),"Unapproved recommendation biomes and ordinary plains are unchanged");
        for(int seed=0;seed<8;seed++){var plan=new CampPlan(BlockPos.ZERO,"pale",seed,false);check(h,plan.blocks().values().stream().noneMatch(s->s.is(net.minecraft.tags.BlockTags.WOOL))&&plan.blocks().values().stream().anyMatch(s->s.is(Blocks.STRIPPED_SPRUCE_LOG)),"Every new pale house/archive/lab substitutes spruce framing for colored wool");}h.succeed();
    }
    @GameTest public void archiveUsesAtMostTwoFullEvenlyFilledPagesAndPreservesThemThroughStorage(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,180,2));w.setBlock(at,RecordShelves.BLOCKS.get("spruce").defaultBlockState(),3);var shelf=(ChiseledBookShelfBlockEntity)w.getBlockEntity(at);PaleRecords.archive(shelf,2839);var seen=new HashSet<String>();
        for(var tablet:shelf.getItems()){var content=tablet.get(DataComponents.WRITABLE_BOOK_CONTENT);check(h,content.pages().size()>=1&&content.pages().size()<=2,"Generated archive pages obey two-page maximum");for(var text:content.getPages(false).toList()){var rows=text.split("\n");check(h,rows.length==14&&Arrays.stream(rows).allMatch(row->row.length()==18&&row.matches("[a-z]+")),"Every grid fills all eighteen columns and fourteen rows with actual random glyphs");seen.add(text);}check(h,ClayTablets.locked(tablet,w),"Inscriptions remain fired/read-only");}check(h,seen.size()>=6,"Different inherited records contain distinct symbols");h.succeed();
    }
    @GameTest public void portalLaboratoryFacesEntranceAndHasWalkableAisleAndAccessibleSideEquipment(GameTestHelper h){
        for(int seed=0;seed<12;seed++){var plan=new CampPlan(BlockPos.ZERO,"pale",seed,false);var lab=plan.buildings.stream().filter(b->b.use().equals("laboratory")).findFirst().orElseThrow();var blocks=plan.blocks();
            for(int x=0;x<=1;x++)for(int z=-2;z<=3;z++)for(int y=0;y<=1;y++)check(h,blocks.get(plan.buildingAt(lab,x,y,z)).isAir(),"Both entrance-aligned aisle lanes have full native standing clearance in every orientation");
            for(int x=-1;x<=2;x++)for(int y=0;y<=4;y++)if(x==-1||x==2||y==0||y==4)check(h,blocks.get(plan.buildingAt(lab,x,y,-3)).is(dev.primitivesurvival.world.Geology.ROCKS.get("obsidian")),"Native four-wide frame is centered on the two entrance leaves");
            check(h,plan.sites().places().get("laboratory_research").size()==1&&plan.sites().places().get("laboratory_distiller").size()==1&&plan.sites().places().get("laboratory_spirit_still").size()==1,"The reference left bench and both right-hand distillers remain available");var chest=plan.sites().places().get("laboratory_goods").getFirst();check(h,blocks.get(chest).is(Blocks.CHEST)&&blocks.get(chest.above()).isAir(),"Research goods chest has open lid clearance");
        }h.succeed();
    }
    @GameTest(maxTicks=100) public void serverRejectsThirdTabletPageButAcceptsTwoFilteredPages(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);new io.netty.channel.embedded.EmbeddedChannel(connection);p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),connection,p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.getInventory().setSelectedSlot(0);p.getInventory().setItem(0,new ItemStack(ClayTablets.ITEM));var original=p.getMainHandItem().copy();p.connection.handleEditBook(new ServerboundEditBookPacket(0,List.of("one","two","illegal three"),Optional.empty()));
        h.runAfterDelay(5,()->{check(h,ItemStack.matches(original,p.getMainHandItem()),"Forged three-page packet changes no text, state or drying deadline");p.connection.handleEditBook(new ServerboundEditBookPacket(0,List.of("valid one","valid two"),Optional.empty()));h.runAfterDelay(10,()->{check(h,p.getMainHandItem().get(DataComponents.WRITABLE_BOOK_CONTENT).getPages(false).toList().equals(List.of("valid one","valid two")),"Two-page native filtered edits are committed");p.discard();h.succeed();});});
    }
    @GameTest public void wholeBuildingsTurnInwardAndAllReferenceShelvesAreFilled(GameTestHelper h){
        for(String culture:List.of("woodland","river","steppe","arid","pale","neanderthal"))for(int seed=0;seed<12;seed++){
            var plan=new CampPlan(BlockPos.ZERO,culture,seed,false);for(var b:plan.buildings){int half=plan.barbarian?2:b.use().equals("archive")?5:b.use().equals("laboratory")?4:3;var centre=plan.buildingAt(b,0,0,0);var door=plan.buildingAt(b,0,0,half);var out=door.subtract(centre);check(h,-centre.getX()*out.getX()-centre.getZ()*out.getZ()>0,"Every full building's original front now faces the village centre: "+culture);
                var entry=plan.blocks().get(door);check(h,plan.barbarian||culture.equals("steppe")?entry.isAir():entry.getBlock() instanceof DoorBlock,"The actual rotated opening, not a replacement door pasted into another wall");
            }
            if(culture.equals("pale")){check(h,plan.sites().places().get("archive_shelf").size()==90&&plan.sites().places().get("archive_tablet_shelf").size()==90,"F2 archive72 plus lab18 shelves are all registered for six real tablets");check(h,plan.sites().places().get("archive_shelf").stream().allMatch(at->ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.stream().allMatch(p->plan.blocks().get(at).getValue(p))),"All formerly empty positions in the user's capture are filled");var archive=plan.buildings.stream().filter(b->b.use().equals("archive")).findFirst().orElseThrow();check(h,plan.blocks().get(plan.buildingAt(archive,0,0,0)).isAir(),"F2 archive middle remains empty instead of an invented central table");}
        }h.succeed();
    }
    @GameTest(maxTicks=100) public void darkHandTorchSwapsPreserveOriginalEquipmentAndSavedHandedness(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,140,2));floor(h,at,6);for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){w.setBlock(at.offset(x,3,z),Blocks.STONE.defaultBlockState(),2);if(Math.abs(x)==3||Math.abs(z)==3)for(int y=0;y<3;y++)w.setBlock(at.offset(x,y,z),Blocks.STONE.defaultBlockState(),2);}
        var n=pale(h,at);n.setLeftHanded(true);var original=new ItemStack(Items.IRON_SPEAR);original.set(DataComponents.CUSTOM_NAME,Component.literal("original left hand"));n.setItemSlot(EquipmentSlot.OFFHAND,original.copy());
        h.startSequence().thenWaitUntil(()->{check(h,w.getMaxLocalRawBrightness(n.blockPosition())<=7,"Wait for the sealed fixture to receive native darkness");n.nightLight.tick();check(h,dev.primitivesurvival.fire.Torches.is(n.getOffhandItem())&&n.getMainArm()==HumanoidArm.RIGHT,"Real darkness equips the torch in the physical left hand even for an originally left-handed NPC");}).thenExecute(()->{var saved=Mercenary288Cases.reload(n);n.discard();saved.nightLight.suspend();check(h,ItemStack.matches(saved.getOffhandItem(),original)&&saved.getMainArm()==HumanoidArm.LEFT,"Day/stow after reload restores exact displaced item and original handedness");saved.discard();}).thenSucceed();
    }
    @GameTest public void paleCombatDrinkConsumesOwnedDoseReturnsBottleAndRestoresWeapon(GameTestHelper h){
        var w=h.getLevel();var at=h.absolutePos(new BlockPos(2,220,2));floor(h,at,5);var n=pale(h,at);n.setNoAi(false);n.archer(false);n.stock().clearContent();n.cargo.clearContent();var weapon=n.getMainHandItem().copy();var drink=new ItemStack(dev.primitivesurvival.brewing.BrewingItems.STIMULANT);drink.set(ModComponents.HERBAL_DOSE,dev.primitivesurvival.brewing.BrewingData.dose(List.of("ginseng","willow")));var expectedDose=drink.get(ModComponents.HERBAL_DOSE);n.stock().setItem(4,drink);
        var wart=new ItemStack(dev.primitivesurvival.brewing.BrewingItems.STIMULANT);
        wart.set(ModComponents.HERBAL_DOSE,dev.primitivesurvival.brewing.BrewingData.dose(List.of("nether_wart")));
        var offer=new net.minecraft.world.SimpleContainer(wart.copy());
        check(h,CampMarket.judgement(n,offer,new net.minecraft.world.SimpleContainer(1))==2&&ItemStack.matches(wart,offer.getItem(0)),"Pale traders decline Nether infusions without consuming them");
        n.stock().setItem(1,wart.copy());
        var enemy=EntityTypes.ZOMBIE.create(w,EntitySpawnReason.COMMAND);enemy.setNoAi(true);enemy.setPos(n.position().add(24,0,0));w.addFreshEntity(enemy);
        boolean used=false;for(int tick=0;tick<70;tick++){if(!n.drinkingMedicine())n.setTarget(enemy);n.returningFromCombat=true;n.tick();used|=n.drinkingMedicine();}
        check(h,ItemStack.matches(n.stock().getItem(1),wart),"Existing Nether infusion is preserved and skipped in combat");
        check(h,used,"A real combat target starts native 32-tick consumption of an owned infused bottle");check(h,ItemStack.matches(weapon,n.getMainHandItem())&&n.stock().getItem(4).is(Items.GLASS_BOTTLE),"One bottle is consumed, its empty returned and exact weapon restored");check(h,expectedDose.effects().stream().allMatch(e->n.hasEffect(dev.primitivesurvival.brewing.BrewingEffects.effect(e.id()))),"The actual saved dose effects apply to the NPC");n.discard();enemy.discard();h.succeed();
    }
    @GameTest public void normalTribeUsesTraderVoiceAndAllFourNpcTypesUseSparseAmbientCadence(GameTestHelper h)throws Exception{
        var ambient=TribeNpc.class.getDeclaredMethod("getAmbientSound");var hurt=TribeNpc.class.getDeclaredMethod("getHurtSound",net.minecraft.world.damagesource.DamageSource.class);var death=TribeNpc.class.getDeclaredMethod("getDeathSound");ambient.setAccessible(true);hurt.setAccessible(true);death.setAccessible(true);
        for(String role:List.of("tribesman","pale_tribesman","neanderthal")){var n=Tribes.TYPES.get(role).create(h.getLevel(),EntitySpawnReason.COMMAND);check(h,n.getAmbientSoundInterval()==1200,"One-minute quiet interval for "+role);if(role.equals("tribesman"))check(h,ambient.invoke(n)==net.minecraft.sounds.SoundEvents.WANDERING_TRADER_AMBIENT&&hurt.invoke(n,n.damageSources().generic())==net.minecraft.sounds.SoundEvents.WANDERING_TRADER_HURT&&death.invoke(n)==net.minecraft.sounds.SoundEvents.WANDERING_TRADER_DEATH,"Normal tribe uses the actual trader ambient, hurt and death voice");n.discard();}var trader=EntityTypes.WANDERING_TRADER.create(h.getLevel(),EntitySpawnReason.COMMAND);check(h,trader.getAmbientSoundInterval()==1200,"Native roaming trader shares the quiet cadence");trader.discard();h.succeed();
    }
}
