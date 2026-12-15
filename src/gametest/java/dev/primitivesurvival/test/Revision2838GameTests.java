package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.equipment.HelmetHorns;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class Revision2838GameTests {
    static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    static Item horn(String kind){return kind.equals("aurochs")?Archery.HORN:ModItems.ANTLER;}
    static String recipe(String kind){return "primitive_survival:helmet_horns/"+kind;}
    static void grid(ServerPlayer p,ItemStack helmet,String kind,int row){p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);var grid=p.inventoryMenu.getCraftSlots();grid.setItem(row*3,new ItemStack(horn(kind),3));grid.setItem(row*3+1,helmet);grid.setItem(row*3+2,new ItemStack(horn(kind),4));grid.setItem(resinSlot(row),new ItemStack(ModItems.RESIN,2));HandCrafting.refresh(p);}
    static int resinSlot(int row){return row==2?4:row*3+4;}
    @GameTest public void everyHelmetAndBothHornRecipesCraftInAllThreeRowsWithoutLosingComponents(GameTestHelper h){
        var p=Revision2836GameTests.player(h);int kinds=0;
        for(var holder:BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.HEAD_ARMOR))for(String kind:List.of("aurochs","deer"))for(int row=0;row<3;row++){
            var helmet=new ItemStack(holder);check(h,HelmetHorns.eligible(helmet),"Every actual head_armor helmet participates: "+holder.getRegisteredName());helmet.set(DataComponents.CUSTOM_NAME,Component.literal("kept helmet"));helmet.setDamageValue(7);helmet.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PROTECTION),2);if(helmet.is(MeteoricIron.ITEMS.get("meteoric_iron_helmet")))helmet=MeteoricFinish.finish(helmet);if(MeteoricFinish.gear(helmet))dev.primitivesurvival.crafting.RecipeKnowledge.learn(p,dev.primitivesurvival.crafting.RecipeLessons.METEORIC_IRON);var expected=helmet.copy();expected.set(ModComponents.HELMET_HORNS,kind);
            grid(p,helmet,kind,row);check(h,HandCrafting.selected(p).equals(recipe(kind)),"Manual translated horizontal layout selects the correct recipe");check(h,HandCrafting.craft(p,recipe(kind),1,Map.of(),false).equals("crafted:1"),"Real hand craft succeeds");var output=p.inventoryMenu.getCarried();check(h,ItemStack.isSameItemSameComponents(expected,output)&&output.getCount()==1,"ID, name, enchantment, etching, attributes and actual wear remain unchanged");check(h,p.inventoryMenu.getCraftSlots().getItem(row*3).getCount()==2&&p.inventoryMenu.getCraftSlots().getItem(row*3+1).isEmpty()&&p.inventoryMenu.getCraftSlots().getItem(row*3+2).getCount()==3,"Exactly one helmet and one horn from each side consumed");
            check(h,p.inventoryMenu.getCraftSlots().getItem(resinSlot(row)).getCount()==1,"Horn decorations consume one resin");
            var ops=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);var loaded=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,output).getOrThrow()).getOrThrow();check(h,ItemStack.isSameItemSameComponents(output,loaded),"Decoration and all native data survive codec reopening");kinds++;
        }check(h,kinds>=60,"Includes all native and mod helmets, not only metal mod items");p.discard();h.succeed();
    }
    @GameTest public void invalidOrBlockedHelmetDecorationConsumesNothing(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var row=RecipeCatalog.all().get(recipe("aurochs"));
        for(int bad=0;bad<7;bad++){
            grid(p,new ItemStack(Items.IRON_HELMET),"aurochs",1);var g=p.inventoryMenu.getCraftSlots();
            if(bad==0){g.setItem(3,ItemStack.EMPTY);g.setItem(5,ItemStack.EMPTY);g.setItem(1,new ItemStack(Archery.HORN));g.setItem(7,new ItemStack(Archery.HORN));}
            if(bad==1)g.setItem(5,new ItemStack(ModItems.ANTLER));if(bad==2)g.setItem(0,new ItemStack(Items.DIRT));if(bad==3)g.getItem(4).set(ModComponents.HELMET_HORNS,"deer");if(bad==4)p.inventoryMenu.setCarried(new ItemStack(Items.DIRT));if(bad==5)for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            if(bad==6)g.setItem(7,ItemStack.EMPTY);
            var before=new ArrayList<ItemStack>();for(int i=0;i<9;i++)before.add(g.getItem(i).copy());var cursor=p.inventoryMenu.getCarried().copy();((SelectedRecipe)p.inventoryMenu).primitive$select(recipe("aurochs"));var status=HandCrafting.craft(p,recipe("aurochs"),1,Map.of(),bad==5);check(h,!status.startsWith("crafted:"),"Vertical/mixed/extra/repeated/blocked decorations rejected: "+bad);
            for(int i=0;i<9;i++)check(h,ItemStack.matches(before.get(i),g.getItem(i)),"Failed craft never consumes inputs: "+bad);check(h,ItemStack.matches(cursor,p.inventoryMenu.getCarried()),"Failed craft never replaces cursor");
        }check(h,!HelmetHorns.eligible(new ItemStack(Items.CARVED_PUMPKIN)),"Ordinary headwear is not a helmet");p.discard();h.succeed();
    }
    @GameTest public void decorativeHornsNeverChangeNativeDimensionsOrDoorClearance(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var base=h.absolutePos(new BlockPos(0,180,0));var w=h.getLevel();for(int x=0;x<3;x++)for(int z=0;z<8;z++){w.setBlock(base.offset(x,0,z),Blocks.STONE.defaultBlockState(),3);w.setBlock(base.offset(x,3,z),Blocks.STONE.defaultBlockState(),3);if(x!=1)for(int y=1;y<=2;y++)w.setBlock(base.offset(x,y,z),Blocks.STONE.defaultBlockState(),3);}
        var start=Vec3.atBottomCenterOf(base.offset(1,1,1));double plain=0;var before=p.getDimensions(Pose.STANDING);
        for(String kind:List.of("plain","aurochs","deer")){var helmet=new ItemStack(Items.IRON_HELMET);p.setItemSlot(EquipmentSlot.HEAD,kind.equals("plain")?helmet:HelmetHorns.finish(helmet,kind));p.setPos(start);p.doTick();for(int i=0;i<15;i++)p.move(MoverType.SELF,new Vec3(0,0,.25));check(h,p.getZ()-start.z>3.7,"Actual native physics passes a one-wide two-high corridor: "+kind);if(kind.equals("plain"))plain=p.getZ();else check(h,Math.abs(p.getZ()-plain)<1e-6&&p.getDimensions(Pose.STANDING).equals(before),"Visual decoration never expands collision or affects passage");}p.discard();h.succeed();
    }
    @GameTest public void animalSkinsAndBonesUseSpeciesAndActualStandingSize(GameTestHelper h){
        var w=h.getLevel();var counts=new TreeMap<String,Integer>();
        var types=new ArrayList<EntityType<?>>(List.of(EntityTypes.COW,EntityTypes.PIG,EntityTypes.SHEEP,EntityTypes.RABBIT,EntityTypes.CHICKEN,EntityTypes.PARROT,EntityTypes.TURTLE,EntityTypes.FROG,EntityTypes.AXOLOTL,EntityTypes.ARMADILLO,EntityTypes.SNIFFER,EntityTypes.POLAR_BEAR,EntityTypes.GOAT,EntityTypes.WOLF,EntityTypes.DOLPHIN,EntityTypes.SQUID,EntityTypes.GLOW_SQUID,EntityTypes.BAT));types.addAll(dev.primitivesurvival.entities.Wildlife.TYPES.values());
        for(var type:types){var animal=(LivingEntity)type.create(w,EntitySpawnReason.COMMAND);animal.setPos(h.absoluteVec(new Vec3(1,180,1)));if(animal instanceof Mob m)m.setNoAi(true);w.addFreshEntity(animal);var body=Carcasses.create(w,animal,animal.damageSources().generic());String name=BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();int bones=body.getItem(2).is(Items.BONE)?body.getItem(2).getCount():0;check(h,bones==CarcassYields.bones(animal),"Stored corpse bones use actual standing size: "+name);counts.put(name,bones);
            if(List.of(EntityTypes.PARROT,EntityTypes.TURTLE,EntityTypes.FROG,EntityTypes.AXOLOTL,EntityTypes.ARMADILLO,EntityTypes.SNIFFER,EntityTypes.SQUID,EntityTypes.GLOW_SQUID,EntityTypes.DOLPHIN,EntityTypes.BAT).contains(type))check(h,!body.getItem(1).is(Items.LEATHER),"No blanket leather on unsuitable species: "+name);
            if(type==dev.primitivesurvival.entities.Wildlife.TYPES.get("mouflon"))check(h,body.getItem(1).is(Items.WOOL.pick(DyeColor.BROWN))&&body.getItem(1).getCount()==2,"Mouflon wool remains two coarse brown units, not leather");if(type==EntityTypes.COW)check(h,body.getItem(1).is(Items.LEATHER)&&body.getItem(1).getCount()==2,"Cow leather preserved");if(type==EntityTypes.RABBIT)check(h,body.getItem(1).is(Items.RABBIT_HIDE),"Rabbit keeps rabbit hide");if(type==EntityTypes.CHICKEN)check(h,body.getItem(1).is(Items.FEATHER)&&body.getItem(1).getCount()==4,"Chicken keeps four feathers");if(type==EntityTypes.SHEEP)check(h,body.getItem(1).is(Items.WOOL.pick(DyeColor.WHITE)),"Sheep keeps wool rather than leather");body.discard();animal.discard();
        }check(h,counts.get("primitive_survival:aurochs")==16&&counts.get("primitive_survival:deer")==5&&counts.get("primitive_survival:boar")==3&&counts.get("minecraft:rabbit")==1&&counts.get("minecraft:squid")==0&&counts.get("minecraft:bat")==0,"Body-size tiers and no-usable-bone species match the approved formula");PrimitiveSurvival.LOGGER.info("REVISION2838_ANIMAL_YIELDS {}",counts);h.succeed();
    }
    @GameTest public void actualAnimalDeathCreatesOneCorrectCorpseAndOldBodiesAreNotRewritten(GameTestHelper h){
        var w=h.getLevel();var at=h.absoluteVec(new Vec3(1,180,1));for(var type:List.of(EntityTypes.PARROT,EntityTypes.COW,EntityTypes.SQUID)){
            var animal=type.create(w,EntitySpawnReason.COMMAND);animal.setPos(at);animal.setNoAi(true);w.addFreshEntity(animal);animal.hurtServer(w,animal.damageSources().genericKill(),1000);var bodies=w.getEntitiesOfClass(CarcassEntity.class,new AABB(at,at).inflate(4),e->animal.getUUID().equals(e.source()));check(h,bodies.size()==1,"Actual death makes one corpse");var body=bodies.getFirst();if(type==EntityTypes.PARROT)check(h,body.getItem(1).is(Items.FEATHER)&&body.getItem(1).getCount()==2&&body.getItem(2).getCount()==1,"Real parrot death has feathers instead of leather and one bone material");if(type==EntityTypes.SQUID)check(h,body.getItem(1).is(Items.INK_SAC)&&body.getItem(2).isEmpty(),"Native ink is preserved with no invented squid skeleton");
            body.setItem(2,new ItemStack(Items.BONE,11));var loaded=Mercenary288Cases.reload(body);check(h,loaded.getItem(2).getCount()==11,"Already stored corpse resources are never regenerated from new rules");loaded.discard();body.discard();animal.discard();
        }var baby=EntityTypes.COW.create(w,EntitySpawnReason.COMMAND);baby.setBaby(true);var body=Carcasses.create(w,baby);check(h,body.getItem(0).getCount()==1&&body.getItem(1).getCount()==1&&body.getItem(2).isEmpty(),"Calf yields small portions without adult bones");body.discard();baby.discard();h.succeed();
    }
    @GameTest public void traderRetaliatesToIntentBeforeDamageAndRemembersOtherAnnouncedEnemies(GameTestHelper h){
        var w=h.getLevel();var at=h.absoluteVec(new Vec3(1,180,1));var trader=EntityTypes.WANDERING_TRADER.create(w,EntitySpawnReason.COMMAND);trader.setPos(at);trader.setNoAi(true);w.addFreshEntity(trader);var state=((RoamingTraderAccess)trader).roaming();var reserve=state.reserve().copy();float health=trader.getHealth();
        var first=EntityTypes.ZOMBIE.create(w,EntitySpawnReason.COMMAND);first.setPos(at.add(2,0,0));first.setNoAi(true);w.addFreshEntity(first);first.setTarget(trader);check(h,trader.getTarget()==first&&trader.getHealth()==health,"Native setTarget immediately provokes the trader before any hit");check(h,ItemStack.matches(reserve,state.reserve())&&!trader.isUsingItem(),"Intent alone does not consume the finite potion");
        var next=EntityTypes.ZOMBIE.create(w,EntitySpawnReason.COMMAND);next.setPos(at.add(3,0,0));next.setNoAi(true);w.addFreshEntity(next);next.setTarget(trader);first.discard();trader.tickCount=5;state.updateThreats();check(h,trader.getTarget()==next,"After the first opponent dies, a previously announced enemy is selected without a world scan");next.discard();trader.tickCount=10;state.updateThreats();check(h,trader.getTarget()==null,"No dead threat permanently blocks trading");trader.discard();h.succeed();
    }
    @GameTest public void mutualTradersAndBrainDrivenThreatsNeverLoopOrNeedFirstHit(GameTestHelper h){
        var w=h.getLevel();var at=h.absoluteVec(new Vec3(1,180,1));var a=EntityTypes.WANDERING_TRADER.create(w,EntitySpawnReason.COMMAND);var b=EntityTypes.WANDERING_TRADER.create(w,EntitySpawnReason.COMMAND);a.setPos(at);b.setPos(at.add(1,0,0));a.setNoAi(true);b.setNoAi(true);w.addFreshEntity(a);w.addFreshEntity(b);a.setTarget(b);check(h,a.getTarget()==b&&b.getTarget()==a,"Mutual target notices terminate without recursive setTarget");a.setTarget(null);b.setTarget(null);
        var hoglin=EntityTypes.HOGLIN.create(w,EntitySpawnReason.COMMAND);hoglin.setPos(at.add(2,0,0));hoglin.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET,a);check(h,hoglin.getTarget()==a,"Brain attack memory actually targets the trader");try{var method=Mob.class.getDeclaredMethod("serverAiStep");method.setAccessible(true);method.invoke(hoglin);}catch(ReflectiveOperationException e){throw new AssertionError(e);}check(h,a.getTarget()==hoglin,"Native brain AI step announces the same threat without a setTarget call or first hit");hoglin.discard();a.discard();b.discard();h.succeed();
    }
    static void frame(ServerLevel world,BlockPos base,BlockStateFrame material,Direction.Axis axis){for(int x=0;x<4;x++)for(int y=0;y<5;y++){var pos=base.offset(axis==Direction.Axis.X?x:0,y,axis==Direction.Axis.Z?x:0);world.setBlock(pos,x==0||x==3||y==0||y==4?material.state:Blocks.AIR.defaultBlockState(),3);}}
    record BlockStateFrame(net.minecraft.world.level.block.state.BlockState state){}
    @GameTest public void flintIgnitionCannotActivateNativeOrUnifiedFramesInEitherDimension(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var origin=h.absolutePos(new BlockPos(1,180,1));int index=0;
        for(var world:List.of(h.getLevel(),h.getLevel().getServer().getLevel(Level.NETHER)))for(var block:List.of(Blocks.OBSIDIAN,dev.primitivesurvival.world.Geology.ROCKS.get("obsidian")))for(var axis:List.of(Direction.Axis.X,Direction.Axis.Z)){
            var base=origin.offset(index++*6,0,0);frame(world,base,new BlockStateFrame(block.defaultBlockState()),axis);var inside=base.offset(axis==Direction.Axis.X?1:0,1,axis==Direction.Axis.Z?1:0);check(h,net.minecraft.world.level.portal.PortalShape.findEmptyPortalShape(world,inside,axis).isPresent(),"Frame recognition remains valid for existing portal functions");world.setBlockAndUpdate(inside,BaseFireBlock.getState(world,inside));check(h,world.getBlockState(inside).is(Blocks.FIRE),"Ordinary fire remains, without creating a portal");for(int y=1;y<4;y++)for(int x=1;x<3;x++)check(h,!world.getBlockState(base.offset(axis==Direction.Axis.X?x:0,y,axis==Direction.Axis.Z?x:0)).is(Blocks.NETHER_PORTAL),"Fire from any caller never activates the frame");
        }var base=origin.offset(0,0,12);frame(h.getLevel(),base,new BlockStateFrame(Blocks.OBSIDIAN.defaultBlockState()),Direction.Axis.X);var bottom=base.offset(1,0,0);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.FLINT_AND_STEEL));var used=p.getMainHandItem();used.useOn(new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(bottom).add(0,.5,0),Direction.UP,bottom,false)));check(h,used.getDamageValue()==1&&h.getLevel().getBlockState(bottom.above()).is(Blocks.FIRE),"Actual native flint use spends durability and lights ordinary fire, not a portal");p.discard();h.succeed();
    }
    @GameTest public void realRedstoneDispenserIgnitesFrameWithoutOpeningPortal(GameTestHelper h){
        var w=h.getLevel();var base=h.absolutePos(new BlockPos(1,180,1));frame(w,base,new BlockStateFrame(Blocks.OBSIDIAN.defaultBlockState()),Direction.Axis.X);var inside=base.offset(1,1,0);var dispenser=inside.north();w.setBlock(dispenser,Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING,Direction.SOUTH),3);((Container)w.getBlockEntity(dispenser)).setItem(0,new ItemStack(Items.FLINT_AND_STEEL));w.setBlock(dispenser.north(),Blocks.REDSTONE_BLOCK.defaultBlockState(),3);
        h.runAfterDelay(12,()->{check(h,w.getBlockState(inside).is(Blocks.FIRE)&&((Container)w.getBlockEntity(dispenser)).getItem(0).getDamageValue()==1,"Actual powered dispenser uses its flint and lights fire");check(h,!w.getBlockState(inside.above()).is(Blocks.NETHER_PORTAL),"No portal interior after scheduled dispenser activation");h.succeed();});
    }
    @GameTest public void everyGemExceptLapisAndGarnetUsesTheSameNativeFoil(GameTestHelper h){
        for(var item:List.of(Minerals.ROUGH_RUBY,Minerals.ROUGH_SAPPHIRE,Minerals.ROUGH_OPAL,Minerals.RUBY,Minerals.SAPPHIRE,Minerals.OPAL,Items.DIAMOND,Items.EMERALD,Items.AMETHYST_SHARD,Items.QUARTZ)){var stack=new ItemStack(item);check(h,stack.hasFoil()&&stack.getOrDefault(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,false),"All active gems and compatible old IDs use native opal foil: "+item);}
        for(var item:List.of(Minerals.ROUGH_GARNET,Minerals.GARNET,Items.LAPIS_LAZULI))check(h,!new ItemStack(item).hasFoil(),"Explicit garnet/lapis exclusions keep ordinary appearance");h.succeed();
    }
    @GameTest public void allSixtyThreeRawInfusionsCraftWithExactHerbsAndNoExtraBottles(GameTestHelper h){
        var p=Revision2836GameTests.player(h);var grid=p.inventoryMenu.getCraftSlots();int count=0;for(var entry:RecipeCatalog.all().entrySet())if(entry.getKey().startsWith("primitive_survival:brewing/infuse_")||entry.getKey().equals("primitive_survival:brewing/ultimate")){
            grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);var row=entry.getValue();var recipe=RecipeCatalog.resolve(entry.getKey(),row,true);for(int i=0;i<recipe.materials().size();i++)grid.setItem((i*4+2)%9,new ItemStack(RecipeCatalog.item(recipe.materials().get(i).items().iterator().next())));HandCrafting.refresh(p);check(h,HandCrafting.craft(p,entry.getKey(),1,Map.of(),false).equals("crafted:1"),"Direct raw infusion works across both former families: "+entry.getKey());var output=p.inventoryMenu.getCarried();var dose=output.get(ModComponents.HERBAL_DOSE);var herbs=dev.primitivesurvival.brewing.BrewingData.herbs(row);check(h,dose.herbs().equals(herbs)&&dose.effects().stream().map(dev.primitivesurvival.brewing.HerbalDose.Effect::id).distinct().count()==dose.effects().size(),"Only actual distinct ingredients and capped non-stacking effects enter the bottle");check(h,output.is(herbs.size()==7?dev.primitivesurvival.brewing.BrewingItems.ULTIMATE:dev.primitivesurvival.brewing.BrewingItems.STIMULANT)&&output.getCount()==1&&grid.isEmpty()&&p.getInventory().countItem(Items.GLASS_BOTTLE)==0,"One spirit container becomes one medicine, with no invented empty bottle");check(h,output.getHoverName().getString().contains("("),"The actual ingredients appear in the item name");count++;
        }check(h,count==64,"All six ordinary herb subsets and the seven-herb potion are covered");p.discard();h.succeed();
    }

}
