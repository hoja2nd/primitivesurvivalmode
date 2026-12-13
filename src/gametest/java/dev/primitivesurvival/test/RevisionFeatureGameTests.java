package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.equipment.*;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.fire.Torches;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.Pines;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
public final class RevisionFeatureGameTests {
    private void check(GameTestHelper h,boolean okay,String message){h.assertTrue(okay,Component.literal(message));}
    private ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    private <T> void appearanceRoundTrip(GameTestHelper h,net.minecraft.world.entity.animal.Animal animal,net.minecraft.core.component.DataComponentType<T> component,T value){
        animal.setComponent(component,value);animal.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));var body=Carcasses.create(h.getLevel(),animal);
        check(h,value.equals(body.clientVisual().get(component)),"Fallen renderer preserves native variant "+value);
        var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess());body.saveWithoutId(out);
        var loaded=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));
        check(h,value.equals(loaded.clientVisual().get(component)),"Native variant persists after carcass save/reload");body.discard();
    }
    @GameTest public void climateAnimalVariantsSurviveDeathRenderingAndSave(GameTestHelper h){
        var world=h.getLevel();
        for(var variant:world.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.COW_VARIANT).listElements().toList())appearanceRoundTrip(h,EntityTypes.COW.create(world,EntitySpawnReason.COMMAND),DataComponents.COW_VARIANT,variant);
        for(var variant:world.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.PIG_VARIANT).listElements().toList())appearanceRoundTrip(h,EntityTypes.PIG.create(world,EntitySpawnReason.COMMAND),DataComponents.PIG_VARIANT,variant);
        for(var variant:world.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.CHICKEN_VARIANT).listElements().toList())appearanceRoundTrip(h,EntityTypes.CHICKEN.create(world,EntitySpawnReason.COMMAND),DataComponents.CHICKEN_VARIANT,variant);
        for(var variant:world.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WOLF_VARIANT).listElements().toList())appearanceRoundTrip(h,EntityTypes.WOLF.create(world,EntitySpawnReason.COMMAND),DataComponents.WOLF_VARIANT,variant);
        for(var variant:net.minecraft.world.entity.animal.fox.Fox.Variant.values())appearanceRoundTrip(h,EntityTypes.FOX.create(world,EntitySpawnReason.COMMAND),DataComponents.FOX_VARIANT,variant);
        h.succeed();
    }
    @GameTest public void camelCarcassClickBoxFollowsOnlyItsFallenBodyAndCannotPush(GameTestHelper h){
        var camel=EntityTypes.CAMEL.create(h.getLevel(),EntitySpawnReason.COMMAND);camel.setYRot(0);camel.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));var body=Carcasses.create(h.getLevel(),camel);
        var bounds=body.getBoundingBox();
        check(h,Math.abs(bounds.getXsize()-camel.getBbHeight())<.05&&Math.abs(bounds.getZsize()-camel.getBbWidth())<.05,"Interaction box follows fallen dimensions: "+bounds+" camel="+camel.getBbHeight()+"/"+camel.getBbWidth()+" yaw="+body.getYRot());
        check(h,!bounds.contains(body.position().add(-1,1,0))&&body.getPickRadius()==0,"Empty space behind the feet and extra pick margin are excluded");
        check(h,bounds.clip(body.position().add(-4,1.3,0),body.position().add(4,1.3,0)).isPresent(),"Fallen torso remains clickable");
        body.setYRot(90);check(h,Math.abs(body.getBoundingBox().getZsize()-camel.getBbHeight())<.05,"Bounds turn with the rendered body");
        var other=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);other.setNoAi(true);other.setPos(body.position().add(.25,0,.25));h.getLevel().addFreshEntity(other);other.setDeltaMovement(Vec3.ZERO);
        body.push(other);body.tick();check(h,other.getDeltaMovement().horizontalDistanceSqr()==0,"Carcass cannot push nearby living entities");h.succeed();
    }
    @GameTest(maxTicks=100) public void carcassFallsAtNativeGravelSpeedAndRestsOnGround(GameTestHelper h){
        var world=h.getLevel();var ground=h.absolutePos(new BlockPos(2,1,2));
        for(int x=-2;x<=5;x++)for(int z=-2;z<=5;z++)for(int y=0;y<=18;y++)world.setBlock(ground.offset(x,y,z),(y==0?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);
        var start=ground.above(16);world.setBlock(start,Blocks.GRAVEL.defaultBlockState(),2);
        var gravel=net.minecraft.world.entity.item.FallingBlockEntity.fall(world,start,Blocks.GRAVEL.defaultBlockState());
        var cow=EntityTypes.COW.create(world,EntitySpawnReason.COMMAND);cow.setYRot(0);cow.setPos(gravel.position().add(2,0,0));var body=Carcasses.create(world,cow);
        for(int tick=1;tick<=10;tick++)h.runAtTickTime(tick,()->{
            check(h,Math.abs(body.getY()-gravel.getY())<.00001&&Math.abs(body.getDeltaMovement().y-gravel.getDeltaMovement().y)<.00001,"Carcass and real falling gravel have equal per-tick fall speed");
        });
        h.runAtTickTime(60,()->{check(h,body.onGround()&&Math.abs(body.getBoundingBox().minY-(ground.getY()+1))<.001,"Fallen carcass rests on ground: "+body.position()+" box="+body.getBoundingBox()+" ground="+ground+" onGround="+body.onGround());
            world.setBlock(ground.offset(2,0,0),Blocks.AIR.defaultBlockState(),2);world.setBlock(ground.offset(3,0,0),Blocks.AIR.defaultBlockState(),2);});
        h.runAtTickTime(65,()->{check(h,body.getY()<ground.getY()+1,"Removing all support makes the carcass fall again");h.succeed();});
    }
    @GameTest public void fixedDoorLayoutConsumesEveryCellAndRejectsWrongPositions(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(Items.OAK_PLANKS,12));p.getInventory().setItem(1,new ItemStack(ModItems.METAL_NAIL,8));p.getInventory().setItem(2,new ItemStack(ModItems.STONE_AXE));p.getInventory().setItem(3,new ItemStack(ModItems.GRANITE_PEBBLE));
        String id="primitive_survival:oak_door";HandCrafting.select(p,id);HandCrafting.select(p,id);var grid=p.inventoryMenu.getCraftSlots();
        check(h,grid.getItem(0).getCount()==2&&grid.getItem(2).getCount()==4&&grid.getItem(8).getCount()==2,"Book uses the fixed plank and nail cells");
        check(h,HandCrafting.craft(p,id,1,Map.of()).equals("crafted:1"),"First door crafts");
        for(int cell:new int[]{0,1,3,4,6,7})check(h,grid.getItem(cell).getCount()==1,"Every plank cell consumes one per craft");
        var plank=grid.getItem(0);grid.setItem(0,grid.getItem(2));grid.setItem(2,plank);
        check(h,HandCrafting.craft(p,id,1,Map.of()).equals("wrong_layout"),"Correct totals in wrong positions cannot craft");
        check(h,grid.getItem(0).getCount()==2&&grid.getItem(2).getCount()==1,"Wrong positions consume nothing");h.succeed();
    }
    @GameTest public void retiredResinCannotCraftAndLegacyFlagsNeverReduceWear(GameTestHelper h){
        var p=player(h);var axe=new ItemStack(ModItems.STONE_AXE);axe.setDamageValue(10);axe.set(DataComponents.CUSTOM_NAME,Component.literal("Preserved axe"));axe.set(ModComponents.RESIN_COATED,true);axe.set(ModComponents.RESIN_WEAR,1);p.getInventory().setItem(0,axe);p.getInventory().setItem(1,new ItemStack(ModItems.RESIN));
        check(h,HandCrafting.select(p,"primitive_survival:resin_coating/primitive_survival/stone_axe").equals("unknown_recipe")&&RecipeCatalog.all().values().stream().noneMatch(row->row.has("operation")&&row.get("operation").getAsString().equals("resin_coat")),"Resin coating recipes and operations are removed");
        axe.hurtAndBreak(1,h.getLevel(),p,unused->{});axe.hurtAndBreak(1,h.getLevel(),p,unused->{});check(h,axe.getDamageValue()==12,"Old saved coating flags grant no native durability bonus");
        p.getInventory().setItem(2,new ItemStack(ModItems.STONE_HAMMER));p.getInventory().setItem(3,new ItemStack(Items.OAK_LOG,2));HandCrafting.select(p,"primitive_survival:oak_planks");HandCrafting.select(p,"primitive_survival:oak_planks");check(h,HandCrafting.craft(p,HandCrafting.selected(p),2,Map.of()).equals("crafted:2")&&p.getInventory().getItem(0).getDamageValue()==14,"Crafting also spends full tool wear while preserving legacy item name/state");h.succeed();
    }
    @GameTest public void torchRealTimeLifetimeAndPlacedTorchExpireIntoKindling(GameTestHelper h){
        var torch=new ItemStack(Torches.ITEM);long before=dev.primitivesurvival.fire.LightingClock.now();Torches.start(torch);long deadline=torch.get(ModComponents.TORCH_DEADLINE);
        check(h,deadline>=before+1200000&&deadline<=dev.primitivesurvival.fire.LightingClock.now()+1200000,"Exactly twenty play minutes on the persistent lighting clock");
        torch.set(ModComponents.TORCH_DEADLINE,before+600000);Torches.tick(torch,before);check(h,torch.getDamageValue()==12000,"Half real time displays half durability");
        check(h,Torches.tick(torch,torch.get(ModComponents.TORCH_DEADLINE)+70000).is(ModItems.KINDLING),"Expired held torch becomes shared kindling");
        var pos=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(pos,Torches.STANDING.defaultBlockState(),3);
        var tile=(Torches.TorchEntity)h.getLevel().getBlockEntity(pos);tile.deadline=before+123456;
        var dropped=net.minecraft.world.level.block.Block.getDrops(tile.getBlockState(),h.getLevel(),pos,tile);
        check(h,dropped.size()==1&&dropped.getFirst().is(Torches.ITEM)&&dropped.getFirst().get(ModComponents.TORCH_DEADLINE)==tile.deadline,"Recovering a torch preserves remaining lifetime");
        tile.deadline=before-70001;Torches.TorchEntity.tick(h.getLevel(),pos,tile.getBlockState(),tile);check(h,h.getLevel().isEmptyBlock(pos),"Placed torch also expires");h.succeed();
    }
    @GameTest public void shieldAndOtherItemsShareTheNativeOffhandAndSaveNormally(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(Items.SHIELD));p.inventoryMenu.quickMoveStack(p,36);
        check(h,ArmShield.equipped(p)&&p.getOffhandItem().is(Items.SHIELD)&&p.inventoryMenu.slots.size()==51,"Shield uses the real offhand, with no extra shield slot");
        check(h,p.inventoryMenu.getSlot(45).mayPlace(new ItemStack(Torches.ITEM))&&p.inventoryMenu.getSlot(45).mayPlace(new ItemStack(Items.SHIELD)),"One native slot accepts both shields and ordinary items");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.OAK_PLANKS));
        var pos=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);p.setPos(Vec3.atCenterOf(pos.offset(2,0,0)));
        var hit=new BlockHitResult(Vec3.atCenterOf(pos.below()),Direction.UP,pos.below(),false);var context=new BlockPlaceContext(p,InteractionHand.MAIN_HAND,p.getMainHandItem(),hit);
        check(h,((BlockItem)Items.OAK_PLANKS).place(context).consumesAction()&&h.getLevel().getBlockState(pos).is(Blocks.OAK_PLANKS),"Native main-hand block placement works while a shield occupies the offhand");
        var saved=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,p.registryAccess());p.saveWithoutId(saved);var restored=player(h);restored.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,restored.registryAccess(),saved.buildResult()));
        check(h,ArmShield.equipped(restored)&&restored.getOffhandItem().is(Items.SHIELD),"The single native offhand shield survives save/load");h.succeed();
    }
    @GameTest public void carcassStorageKnifeGateAndTwoPlayersConserveResources(GameTestHelper h){
        var world=h.getLevel();var deer=Wildlife.TYPES.get("deer").create(world,EntitySpawnReason.COMMAND);var pos=h.absolutePos(new BlockPos(1,2,1));deer.setPos(Vec3.atCenterOf(pos));world.addFreshEntity(deer);
        deer.hurtServer(world,deer.damageSources().genericKill(),1000);var bodies=world.getEntitiesOfClass(CarcassEntity.class,new AABB(pos).inflate(3));check(h,bodies.size()==1,"Animal death creates one persistent carcass");var body=bodies.getFirst();
        check(h,body.getItem(0).is(ModItems.VENISON)&&body.getItem(0).getCount()==7&&body.getItem(3).is(ModItems.ANTLER),"Species-specific meat and antler remain in separate slots");
        var a=player(h);var b=player(h);a.setPos(body.position());b.setPos(body.position());var menuA=new CarcassMenu(1,a.getInventory(),body);var menuB=new CarcassMenu(2,b.getInventory(),body);
        check(h,menuA.quickMoveStack(a,0).isEmpty()&&body.getItem(0).getCount()==7,"No knife cannot take meat");
        b.getInventory().setItem(0,new ItemStack(ModItems.STONE_KNIFE));menuB.quickMoveStack(b,0);menuA.quickMoveStack(a,0);
        check(h,b.getInventory().contains(s->s.is(ModItems.VENISON)&&s.getCount()==7)&&body.getItem(0).isEmpty()&&b.getInventory().getItem(0).getDamageValue()==1,"Two menus never duplicate the same meat and knife wears once");
        var output=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess());body.saveWithoutId(output);var loaded=Carcasses.TYPE.create(world,EntitySpawnReason.LOAD);loaded.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess(),output.buildResult()));
        check(h,loaded.getItem(0).isEmpty()&&loaded.getItem(1).getCount()==2&&loaded.species().equals("primitive_survival:deer"),"Only remaining resources persist after reload");body.expires=world.getGameTime()-1;body.tick();check(h,body.isRemoved(),"Carcass lifetime limits accumulation");h.succeed();
    }
    @GameTest public void carcassHarvestMergesWithPouchBeforeInventoryOrCursor(GameTestHelper h){
        var p=player(h);
        var world=h.getLevel();
        var body=Carcasses.TYPE.create(world,EntitySpawnReason.COMMAND);
        body.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));
        body.expires=world.getGameTime()+6000;
        world.addFreshEntity(body);
        p.setPos(body.position());
        var menu=new CarcassMenu(1,p.getInventory(),body);
        p.containerMenu=menu;
        var knife=new ItemStack(ModItems.STONE_KNIFE);
        p.getInventory().setItem(0,knife);
        p.getInventory().setItem(1,new ItemStack(Items.BEEF,10));
        var pouch=MaterialPouch.get(p);
        var named=new ItemStack(Items.BEEF,20);
        named.set(DataComponents.CUSTOM_NAME,Component.literal("Reserved"));
        pouch.setItem(0,named);
        pouch.setItem(53,new ItemStack(Items.BEEF,63));
        body.setItem(0,new ItemStack(Items.BEEF,4));
        menu.clicked(0,0,ContainerInput.QUICK_MOVE,p);
        check(h,body.getItem(0).isEmpty()&&pouch.getItem(53).getCount()==64&&p.getInventory().countItem(Items.BEEF)==13
            &&pouch.getItem(0).getCount()==20&&pouch.getItem(1).isEmpty()&&ToolWear.damage(knife)==1,
            "Shift-click tops up the matching pouch stack first and sends only overflow to the inventory, with exactly one wear");

        pouch.getItem(53).setCount(62);
        body.setItem(0,new ItemStack(Items.BEEF,6));
        menu.clicked(0,1,ContainerInput.PICKUP,p);
        check(h,body.getItem(0).getCount()==3&&pouch.getItem(53).getCount()==64&&menu.getCarried().getCount()==1&&ToolWear.damage(knife)==2,
            "Right-click takes half and leaves only its overflow on the cursor");
        pouch.getItem(53).setCount(59);
        menu.clicked(0,0,ContainerInput.PICKUP,p);
        check(h,body.getItem(0).isEmpty()&&pouch.getItem(53).getCount()==62&&menu.getCarried().getCount()==1&&ToolWear.damage(knife)==3,
            "A previously held unit remains on the cursor when new material goes to the pouch");

        for(int i=1;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        body.setItem(0,new ItemStack(Items.BEEF,5));
        menu.clicked(0,0,ContainerInput.QUICK_MOVE,p);
        check(h,pouch.getItem(53).getCount()==64&&body.getItem(0).getCount()==3&&ToolWear.damage(knife)==4,
            "With a full inventory, a partial transfer leaves its remainder in the carcass and wears the knife only once");
        menu.clicked(0,0,ContainerInput.QUICK_MOVE,p);
        check(h,body.getItem(0).getCount()==3&&ToolWear.damage(knife)==4,"A blocked transfer conserves resources and tool durability");
        h.succeed();
    }
    @GameTest public void horseCarcassSlidesBesideATrunkButCanStillClimbABank(GameTestHelper h){
        var world=h.getLevel();
        var center=h.absolutePos(new BlockPos(1,120,1));
        for(var floor:BlockPos.betweenClosed(center.offset(-4,-1,-4),center.offset(4,-1,4)))world.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());
        var horse=EntityTypes.HORSE.create(world,EntitySpawnReason.COMMAND);
        horse.setPos(Vec3.atBottomCenterOf(center));
        horse.setYRot(0);
        var obstacle=center.east().above();
        world.setBlockAndUpdate(obstacle,Blocks.JUNGLE_LOG.defaultBlockState());
        var body=Carcasses.create(world,horse);
        check(h,body.getBoundingBox().intersects(new AABB(obstacle)),"The fallen horse really intersects a raised trunk");
        body.tick();
        check(h,body.getY()==center.getY()&&!body.getBoundingBox().intersects(new AABB(obstacle))&&body.getX()<horse.getX(),
            "The horse stays below the tree and gets clear sideways");
        body.discard();
        horse.discard();
        world.removeBlock(obstacle,false);

        var other=EntityTypes.HORSE.create(world,EntitySpawnReason.COMMAND);
        other.setPos(Vec3.atBottomCenterOf(center));
        other.setYRot(0);
        world.setBlockAndUpdate(obstacle.below(),Blocks.STONE.defaultBlockState());
        var embedded=Carcasses.create(world,other);
        embedded.tick();
        check(h,embedded.getY()==center.getY()+1&&embedded.getX()==other.getX(),"A genuine bank overlap still clears upward");
        other.discard();
        h.succeed();
    }
    @GameTest public void carcassOpeningAndBonesRequireKnifeOnEveryServerClick(GameTestHelper h){
        var p=player(h);var world=h.getLevel();
        new net.minecraft.server.network.ServerGamePacketListenerImpl(world.getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));
        var body=Carcasses.TYPE.create(world,EntitySpawnReason.COMMAND);body.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));body.expires=world.getGameTime()+6000;body.setItem(2,new ItemStack(Items.BONE,6));world.addFreshEntity(body);p.setPos(body.position());
        body.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        check(h,p.containerMenu==p.inventoryMenu,"Bare hands cannot open carcass inventory");
        var bag=dev.primitivesurvival.storage.MaterialPouch.get(p);var knife=new ItemStack(ModItems.STONE_KNIFE);knife.setDamageValue(knife.getMaxDamage());bag.setItem(0,knife);
        body.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);check(h,p.containerMenu==p.inventoryMenu,"Exhausted knife cannot open carcass");
        bag.setItem(0,new ItemStack(ModItems.STONE_KNIFE));body.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);
        check(h,p.containerMenu instanceof CarcassMenu,"Usable pouch knife permits opening");var menu=(CarcassMenu)p.containerMenu;
        bag.setItem(0,ItemStack.EMPTY);check(h,!menu.stillValid(p),"Removing knife invalidates an already open menu");
        for(var input:new ContainerInput[]{ContainerInput.PICKUP,ContainerInput.QUICK_MOVE,ContainerInput.SWAP,ContainerInput.THROW,ContainerInput.PICKUP_ALL}){
            menu.clicked(2,0,input,p);check(h,body.getItem(2).getCount()==6&&menu.getCarried().isEmpty(),"No knife cannot extract bones with "+input);
        }
        check(h,menu.quickMoveStack(p,2).isEmpty(),"Direct shift transfer also rechecks the knife");
        bag.setItem(0,new ItemStack(ModItems.STONE_KNIFE));menu.quickMoveStack(p,2);
        check(h,body.getItem(2).isEmpty()&&p.getInventory().contains(s->s.is(Items.BONE)&&s.getCount()==6),"Valid knife allows bone extraction without duplication");h.succeed();
    }
    @GameTest public void pineResinAndDifficultyAndFantasyRulesLoad(GameTestHelper h){
        var world=h.getLevel();var pos=h.absolutePos(new BlockPos(4,2,4));
        // The default fixture is only 8 blocks tall; remove its roof before growing a full tree.
        for(int y=0;y<=11;y++)for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)world.setBlock(pos.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
        world.setBlock(pos.below(),Blocks.DIRT.defaultBlockState(),3);
        check(h,new Pines.PineFeature().place(world,world.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(0),pos),"Pine tree can actually grow");
        check(h,world.getBlockState(pos).is(Pines.LOG)&&Pines.LOG.defaultBlockState().is(net.minecraft.tags.BlockTags.LOGS),"Pine logs participate in the axe-only log rules");
        for(int y=0;y<7;y++)if(world.getBlockState(pos.above(y)).is(Pines.LOG))check(h,world.getBlockState(pos.above(y)).getValue(Pines.PineLog.RESIN_LEVEL)==0,"Sapling-context pine grows with empty resin");
        var first=new DifficultyInstance(Difficulty.HARD,2000000,0,.5F);var inhabited=new DifficultyInstance(Difficulty.HARD,2000000,9000000,.5F);
        check(h,first.getEffectiveDifficulty()==inhabited.getEffectiveDifficulty(),"Remaining in a chunk no longer raises difficulty");
        check(h,!Tribes.fantasySpawnAllowed(EntityTypes.ZOMBIE,EntitySpawnReason.NATURAL)&&Tribes.fantasySpawnAllowed(EntityTypes.ZOMBIE,EntitySpawnReason.COMMAND),"Fantasy natural spawns blocked while command spawn remains");h.succeed();
    }
    @GameTest public void offhandToolsUnlockAndWearAndLoadedFacilityRemainsCraftable(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(ModItems.CHERT_PEBBLE));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ModItems.GRANITE_PEBBLE));
        RecipeKnowledge.discover(p);check(h,RecipeKnowledge.known(p).contains("primitive_survival:chert_flakes"),"Actual left-hand tool qualifies for silent discovery");
        HandCrafting.select(p,"primitive_survival:chert_flakes");check(h,HandCrafting.craft(p,"primitive_survival:chert_flakes",1,Map.of()).equals("crafted:1")&&ToolWear.damage(p.getOffhandItem())==0,"Left-hand stone strikes flakes without wear");
        p.getInventory().setItem(1,new ItemStack(Items.OAK_LOG));p.getInventory().setItem(2,new ItemStack(ModItems.STONE_AXE));HandCrafting.select(p,"primitive_survival:oak_planks");HandCrafting.craft(p,"primitive_survival:oak_planks",1,Map.of());
        check(h,ToolWear.damage(p.getOffhandItem())==1,"Other crafts wear the left-hand striking stone normally");
        var pos=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(pos,dev.primitivesurvival.metallurgy.Facilities.BLOCKS[4].defaultBlockState(),3);var be=(dev.primitivesurvival.metallurgy.FacilityBlockEntity)h.getLevel().getBlockEntity(pos);
        p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);be.setItem(4,new ItemStack(ModItems.IRON_BLOOM,4));p.getInventory().setItem(0,new ItemStack(ModItems.GRANITE_PEBBLE));
        check(h,HandCrafting.canPrepare(p,RecipeCatalog.resolve("primitive_survival:refine_bloom",RecipeCatalog.all().get("primitive_survival:refine_bloom"),true),be,Set.of(0,1,2,3,4,5,6,7,8),Set.of()),"Craftable checkbox sees hearth materials and hammer owned by the player");
        check(h,ModItems.FIRE_HARDENED_SPEAR.getDefaultInstance().getMaxDamage()>Items.WOODEN_SPEAR.getDefaultInstance().getMaxDamage()&&ModItems.FIRE_HARDENED_SPEAR.getDefaultInstance().get(DataComponents.ATTRIBUTE_MODIFIERS).compute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)>Items.WOODEN_SPEAR.getDefaultInstance().get(DataComponents.ATTRIBUTE_MODIFIERS).compute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND),"Hardened spear has greater durability and actual jab attack damage");h.succeed();
    }
}
