package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class HearthStoneRevisionGameTests {
    private void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    @GameTest public void hearthItemsFacePlacerAndKeepDirectionWhenBurningOrTransformed(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var world=h.getLevel();var at=h.absolutePos(new BlockPos(2,2,2));
        var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE})for(var direction:net.minecraft.core.Direction.Plane.HORIZONTAL){
            world.setBlock(at,Blocks.AIR.defaultBlockState(),3);world.setBlock(at.below(),Blocks.DIRT.defaultBlockState(),3);
            p.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(at).add(direction.getStepX()*3,0,direction.getStepZ()*3));p.setYRot(direction.getOpposite().toYRot());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Facilities.BLOCKS[station]));
            var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(at),net.minecraft.core.Direction.UP,at.below(),false);
            var context=new net.minecraft.world.item.context.BlockPlaceContext(p,net.minecraft.world.InteractionHand.MAIN_HAND,p.getMainHandItem(),hit);
            ((BlockItem)p.getMainHandItem().getItem()).place(context);
            var state=world.getBlockState(at);check(h,state.is(Facilities.BLOCKS[station])&&state.getValue(facing)==direction,"Actual item placement faces the player in all four directions");
            var be=(FacilityBlockEntity)world.getBlockEntity(at);be.burn=2;FacilityBlockEntity.tick(world,at,state,be);
            check(h,world.getBlockState(at).getValue(facing)==direction&&world.getBlockState(at).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"Ignition retains facing");
            FacilityBlockEntity.tick(world,at,world.getBlockState(at),be);check(h,world.getBlockState(at).getValue(facing)==direction&&!world.getBlockState(at).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"Extinguishing retains facing");
            for(var rotation:net.minecraft.world.level.block.Rotation.values())check(h,state.rotate(rotation).getValue(facing)==rotation.rotate(direction),"Structure rotation transforms the front correctly");
            for(var mirror:net.minecraft.world.level.block.Mirror.values())check(h,state.mirror(mirror).getValue(facing)==mirror.mirror(direction),"Structure mirrors transform the front correctly");
        }
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){
            var legacy=net.minecraft.nbt.NbtUtils.writeBlockState(Facilities.BLOCKS[station].defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT,true));
            legacy.getCompoundOrEmpty("properties").remove("facing");
            var decoded=net.minecraft.nbt.NbtUtils.readBlockState(world.registryAccess().lookupOrThrow(Registries.BLOCK),legacy);
            check(h,decoded.is(Facilities.BLOCKS[station])&&decoded.getValue(facing)==net.minecraft.core.Direction.NORTH&&decoded.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"Old saved hearth without facing keeps its old north-facing appearance and fire state");
        }h.succeed();
    }
    @GameTest public void hearthPouchFuelKeepsSecondEmberAndNativeCookingAwards(GameTestHelper h) {
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var world=h.getLevel();var at=h.absolutePos(new BlockPos(1,2,1));
        new net.minecraft.server.network.ServerGamePacketListenerImpl(world.getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));
        world.setBlock(at,Facilities.BLOCKS[3].defaultBlockState(),3);var be=(FacilityBlockEntity)world.getBlockEntity(at);
        var bag=dev.primitivesurvival.storage.MaterialPouch.get(p);bag.setItem(0,new ItemStack(ModItems.EMBER));bag.setItem(1,new ItemStack(ModItems.EMBER));bag.setItem(2,new ItemStack(Items.COAL));bag.setItem(3,new ItemStack(Items.OAK_PLANKS));
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(at));
        var menu=new FacilityMenu(1,p.getInventory(),be);
        check(h,menu.clickMenuButton(p,1),"The hearth opens the pouch in its lower inventory");
        for(int i=0;i<4;i++)menu.quickMoveStack(p,58+i);
        int embers=0;for(int i=10;i<15;i++)if(Embers.is(be.getItem(i)))embers++;
        check(h,embers==1&&Embers.is(bag.getItem(1))&&bag.getItem(2).isEmpty()&&bag.getItem(3).isEmpty(),"Manual moves from the pouch accept mixed fuel and exactly one ember");
        be.setItem(4,new ItemStack(Items.CLAY_BALL));for(int i=0;i<200;i++)FacilityBlockEntity.tick(world,at,be.getBlockState(),be);
        check(h,be.getItem(9).is(Items.BRICK),"Manual cooking yields native brick");
        menu.clickMenuButton(p,0);menu.quickMoveStack(p,9);
        check(h,p.getRecipeBook().contains(net.minecraft.resources.ResourceKey.create(Registries.RECIPE,Identifier.parse("minecraft:brick"))),"Taking hearth output preserves native recipe award");h.succeed();
    }
    @GameTest public void fiberBedPlacesBothNativePartsAndDropsOneNewItem(GameTestHelper h) {
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var world=h.getLevel();var at=h.absolutePos(new BlockPos(2,2,2));
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)world.setBlock(at.offset(x,-1,z),Blocks.DIRT.defaultBlockState(),3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(dev.primitivesurvival.equipment.FiberBed.ITEM));
        p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at.below()),net.minecraft.core.Direction.UP,at.below(),false)));
        var foot=world.getBlockState(at);check(h,foot.is(dev.primitivesurvival.equipment.FiberBed.BLOCK),"New bed item places native foot");
        var head=at.relative(foot.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING));
        check(h,world.getBlockState(head).is(dev.primitivesurvival.equipment.FiberBed.BLOCK),"Native bed places linked head");
        check(h,p.gameMode.destroyBlock(at),"Survival breaks fiber bed");
        var drops=world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(3));
        check(h,drops.stream().filter(e->e.getItem().is(dev.primitivesurvival.equipment.FiberBed.ITEM)).mapToInt(e->e.getItem().getCount()).sum()==1,"Both bed parts drop exactly one mod bed");h.succeed();
    }
    @GameTest public void pineResinHarvestRegrowthLeafExclusionAndSeparateDrops(GameTestHelper h) {
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var world=h.getLevel();var pos=h.absolutePos(new BlockPos(2,2,2));
        world.setBlock(pos.below(),Blocks.DIRT.defaultBlockState(),3);
        for(int y=0;y<4;y++)world.setBlock(pos.above(y),dev.primitivesurvival.world.Pines.LOG.defaultBlockState(),3);
        world.setBlock(pos.above(4),dev.primitivesurvival.world.Pines.LEAVES.defaultBlockState(),3);
        var random=net.minecraft.util.RandomSource.create(263);
        for(int i=0;i<2000;i++)world.getBlockState(pos).randomTick(world,pos,random);
        var property=dev.primitivesurvival.world.Pines.PineLog.RESIN_LEVEL;
        check(h,world.getBlockState(pos).getValue(property)==3,"Exposed rooted trunk replenishes resin over random ticks");
        world.getBlockState(pos).useWithoutItem(world,p,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.NORTH,pos,false));
        check(h,world.getBlockState(pos).is(dev.primitivesurvival.world.Pines.LOG)&&world.getBlockState(pos).getValue(property)==0&&!world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2),e->e.getItem().is(ModItems.RESIN)).isEmpty(),"Right click harvest leaves an empty log");
        int before=p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.RESIN)).mapToInt(ItemStack::getCount).sum();
        world.getBlockState(pos).useWithoutItem(world,p,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.NORTH,pos,false));
        check(h,p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.RESIN)).mapToInt(ItemStack::getCount).sum()==before,"Empty trunk cannot duplicate resin");
        world.setBlock(pos.east(),dev.primitivesurvival.world.Pines.LEAVES.defaultBlockState(),3);
        for(int i=0;i<2000;i++)world.getBlockState(pos).randomTick(world,pos,random);
        check(h,world.getBlockState(pos).getValue(property)==0,"Leaf-surrounded trunk never fills");
        world.setBlock(pos.east(),Blocks.AIR.defaultBlockState(),3);world.setBlock(pos,world.getBlockState(pos).setValue(property,3),3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_AXE));check(h,p.gameMode.destroyBlock(pos),"Full pine log can be mined with axe");
        var drops=world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2));
        check(h,drops.stream().anyMatch(e->e.getItem().is(ModItems.RESIN))&&drops.stream().anyMatch(e->e.getItem().is(dev.primitivesurvival.world.Pines.LOG.asItem())),"Mining full trunk drops separate resin and log items");h.succeed();
    }
    @GameTest public void unlitTorchEmberAndExistingTorchIgnition(GameTestHelper h) {
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        p.getInventory().setItem(0,new ItemStack(ModItems.BRANCH));p.getInventory().setItem(1,new ItemStack(ModItems.ROPE));p.getInventory().setItem(2,new ItemStack(ModItems.RESIN));
        check(h,HandCrafting.select(p,"primitive_survival:unlit_torch").isEmpty()&&HandCrafting.craft(p,"primitive_survival:unlit_torch",1,Map.of()).equals("crafted:1"),"Unlit torch uses old materials without ember");
        check(h,p.getInventory().contains(s->s.is(ModItems.UNLIT_TORCH))&&!dev.primitivesurvival.fire.Torches.is(new ItemStack(ModItems.UNLIT_TORCH)),"Unlit item emits no held light");
        p.getInventory().setItem(3,new ItemStack(ModItems.EMBER));
        check(h,HandCrafting.select(p,"primitive_survival:light_torch_ember").isEmpty()&&HandCrafting.craft(p,"primitive_survival:light_torch_ember",1,Map.of()).equals("crafted:1"),"Ember ignites unlit torch");
        var source=p.getInventory().getNonEquipmentItems().stream().filter(dev.primitivesurvival.fire.Torches::is).findFirst().orElseThrow();dev.primitivesurvival.fire.Torches.start(source);long deadline=source.get(ModComponents.TORCH_DEADLINE);
        p.getInventory().setItem(4,new ItemStack(ModItems.UNLIT_TORCH));
        check(h,HandCrafting.select(p,"primitive_survival:light_torch_torch").isEmpty()&&HandCrafting.craft(p,"primitive_survival:light_torch_torch",1,Map.of()).equals("crafted:1"),"Owned lit torch ignites without extra consumed materials");
        check(h,source.get(ModComponents.TORCH_DEADLINE)==deadline&&p.getInventory().getNonEquipmentItems().stream().filter(dev.primitivesurvival.fire.Torches::is).count()==2,"Source torch and its existing lifetime are preserved");
        h.succeed();
    }
    @GameTest public void nineRockCapabilitiesAndFlakeStrikingWear(GameTestHelper h) {
        String[] rocks={"chert","obsidian","quartzite","hornfels","basalt","granite","limestone","sandstone","shale"};
        var tag=TagKey.create(Registries.ITEM,Identifier.parse("primitive_survival:knappable_pebbles"));
        for(int i=0;i<rocks.length;i++) {
            var pebble=new ItemStack(RecipeCatalog.item("primitive_survival:"+rocks[i]+"_pebble"));
            check(h,pebble.is(tag)==(i<4),rocks[i]+" flake capability");
            check(h,ToolFunctions.of(pebble).contains("stone_hammer")==Set.of(2,3,4,5).contains(i),rocks[i]+" hammer capability");
        }
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        for(String rock:List.of("chert","obsidian","quartzite","hornfels")) {
            p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(RecipeCatalog.item("primitive_survival:"+rock+"_pebble")));
            var striker=new ItemStack(ModItems.GRANITE_PEBBLE);ToolWear.set(striker,5);p.getInventory().setItem(1,striker);
            check(h,HandCrafting.select(p,"primitive_survival:"+rock+"_flakes").isEmpty(),"Book places "+rock);
            check(h,HandCrafting.craft(p,"primitive_survival:"+rock+"_flakes",1,Map.of()).equals("crafted:1"),"Every permitted stone makes its own flakes");
            check(h,ToolWear.damage(p.getInventory().getItem(1))==5,"Flake striking never wears hammer stone");
        }
        h.succeed();
    }
    @GameTest public void obsidianWeaponStatsAndTwoLogAxeBreak(GameTestHelper h) {
        Item[] base={ModItems.STONE_KNIFE,ModItems.STONE_AXE,ModItems.STONE_SPEAR};
        Item[] obsidian={ModItems.OBSIDIAN_KNIFE,ModItems.OBSIDIAN_AXE,ModItems.OBSIDIAN_SPEAR};
        for(int i=0;i<base.length;i++) {
            var a=new ItemStack(base[i]);var b=new ItemStack(obsidian[i]);
            var aa=a.get(DataComponents.ATTRIBUTE_MODIFIERS);var bb=b.get(DataComponents.ATTRIBUTE_MODIFIERS);
            check(h,Math.abs(bb.compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)-aa.compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)-(i==0?2:3))<.001,"Updated obsidian weapon damage");
            check(h,Math.abs(bb.compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND)-aa.compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND)*1.15)<.001,"Obsidian speed +15 percent");
            check(h,b.getMaxDamage()==Math.round(a.getMaxDamage()*.35F),"Obsidian maximum durability -65 percent");
        }
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var at=h.absolutePos(new BlockPos(1,2,1));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.OBSIDIAN_AXE));
        h.getLevel().setBlock(at,Blocks.OAK_LOG.defaultBlockState(),3);check(h,p.gameMode.destroyBlock(at),"First real tree block cut");
        check(h,p.getMainHandItem().is(ModItems.OBSIDIAN_AXE)&&p.getMainHandItem().getDamageValue()==17,"First log consumes half the axe");
        h.getLevel().setBlock(at,Blocks.OAK_LOG.defaultBlockState(),3);check(h,p.gameMode.destroyBlock(at),"Second real tree block cut");
        check(h,!p.getMainHandItem().is(ModItems.OBSIDIAN_AXE)&&p.getInventory().contains(s->s.is(ModItems.KINDLING)),"Second log breaks axe into common kindling");
        h.succeed();
    }
    @GameTest public void noVanillaWeaponCoatingsAndIronEquipmentOnlyLargeHearth(GameTestHelper h) {
        for(var entry:RecipeCatalog.all().entrySet()) {
            var row=entry.getValue();String output=row.getAsJsonObject("result").get("item").getAsString();
            if(row.has("operation")&&row.get("operation").getAsString().equals("resin_coat"))
                check(h,!output.startsWith("minecraft:")||output.equals("minecraft:iron_pickaxe"),"No vanilla weapon coating: "+entry.getKey());
            if(output.equals("primitive_survival:iron_knife")||output.equals("primitive_survival:iron_hammer")||output.equals("minecraft:iron_axe")||output.equals("minecraft:iron_pickaxe")) {
                if(!row.has("operation"))check(h,row.get("station").getAsString().equals("hand"),"Finished iron tools assemble by hand from forged heads");
            }
            if(output.matches("primitive_survival:iron_(pickaxe_head|axe_head|knife_blade|hammer_head)"))check(h,row.get("station").getAsString().equals("large_hearth")&&row.get("completion_sound").getAsString().equals("minecraft:block.anvil.use"),"Iron heads require large hearth and native anvil completion sound");
        }
        for(String retired:List.of("charcoal_kiln","bloomery","forge","iron_sand_bloom","hematite_bloom"))check(h,!RecipeCatalog.all().containsKey("primitive_survival:"+retired),"Retired facility recipe hidden");
        check(h,dev.primitivesurvival.equipment.ArmShield.shield(new ItemStack(ModItems.PRIMITIVE_SHIELD)),"New shield has native blocking component");h.succeed();
    }
    @GameTest public void nativeOccupiedFurnaceMigratesAllTenFuelStacks(GameTestHelper h) {
        var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,net.minecraft.core.Direction.WEST),3);
        var old=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getLevel().getBlockEntity(at);
        old.setItem(0,new ItemStack(Items.CLAY_BALL,12));old.setItem(2,new ItemStack(Items.BRICK,7));
        for(int slot:new int[]{1,3,4,5,6,7,8,9,10,11})old.setItem(slot,new ItemStack(Items.CHARCOAL,slot+1));
        dev.primitivesurvival.world.VanillaReplacements.migrateHearth(h.getLevel().getChunkAt(at),at);
        var migrated=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);
        check(h,migrated.getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)==net.minecraft.core.Direction.WEST,"Legacy native furnace keeps its front direction during content-preserving migration");
        check(h,migrated.large()&&migrated.getItem(4).getCount()==12&&migrated.getItem(9).getCount()==7,"Native input and output migrate");
        int total=0;for(int i=10;i<20;i++)total+=migrated.getItem(i).getCount();
        check(h,total==74,"All ten old fuel stacks preserved");
        var saved=migrated.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored=(FacilityBlockEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(at,migrated.getBlockState(),saved,h.getLevel().registryAccess());
        check(h,restored.getItem(19).getCount()==12&&restored.getItem(4).getCount()==12,"New slot layout survives save/load");h.succeed();
    }
}
