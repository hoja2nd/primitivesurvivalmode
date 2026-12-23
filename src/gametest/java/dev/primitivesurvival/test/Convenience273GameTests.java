package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.world.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class Convenience273GameTests {
    @GameTest public void mountingReleasesLegacyBolaSlowButPreservesUnrelatedLongEffects(GameTestHelper h){
        var p=player(h);
        for(var type:List.of(net.minecraft.world.entity.EntityTypes.HORSE,net.minecraft.world.entity.EntityTypes.DONKEY,net.minecraft.world.entity.EntityTypes.MULE))for(int duration:new int[]{35,120}){
            var horse=type.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setPos(p.position());h.getLevel().addFreshEntity(horse);var state=dev.primitivesurvival.mounts.Mounts.state(horse);check(h,state.capture(),"Legacy captured adult can be mounted");horse.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS,duration,1));dev.primitivesurvival.mounts.BolaBindings.bind(horse);p.startRiding(horse);state.begin(p);
            check(h,state.riding()&&!dev.primitivesurvival.mounts.BolaBindings.active(horse)&&horse.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)==(duration>60),"Mounting clears the saved short bola slow and rope while preserving a longer unrelated effect");p.stopRiding();horse.discard();
        }h.succeed();
    }
    @GameTest public void turtleCarcassesKeepNativeUprightDimensionsWhileOtherSpeciesRemainSideways(GameTestHelper h){
        for(boolean baby:List.of(false,true)){
            var t=net.minecraft.world.entity.EntityTypes.TURTLE.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);t.setBaby(baby);t.setPos(h.absoluteVec(new Vec3(2,2,2)));var body=dev.primitivesurvival.carcass.Carcasses.create(h.getLevel(),t);
            for(float yaw:new float[]{0,90,180,270}){body.setYRot(yaw);var b=body.getBoundingBox();check(h,body.upright()&&Math.abs(b.getXsize()-t.getBbWidth())<1e-6&&Math.abs(b.getYsize()-t.getBbHeight()-.04)<1e-6&&Math.abs(b.getCenter().x-t.getX())<1e-6&&Math.abs(b.getCenter().z-t.getZ())<1e-6,"Native adult/baby turtle shell stays centered with original upright width and height at every yaw");}body.discard();
        }
        var cow=net.minecraft.world.entity.EntityTypes.COW.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);var other=dev.primitivesurvival.carcass.Carcasses.create(h.getLevel(),cow);check(h,!other.upright()&&Math.abs(other.getDefaultDimensions(net.minecraft.world.entity.Pose.STANDING).width()-cow.getBbHeight())<1e-6,"Other species retain the original sideways carcass dimensions");other.discard();h.succeed();
    }
    @GameTest public void nativeSpearsAndSavedSharpenedWeaponsUseUpdatedBasesWithoutLosingComponents(GameTestHelper h){
        for(var pair:List.of(Map.entry(Items.STONE_SPEAR,net.minecraft.world.item.ToolMaterial.STONE),Map.entry(Items.COPPER_SPEAR,net.minecraft.world.item.ToolMaterial.COPPER),Map.entry(Items.GOLDEN_SPEAR,net.minecraft.world.item.ToolMaterial.GOLD),Map.entry(Items.DIAMOND_SPEAR,net.minecraft.world.item.ToolMaterial.DIAMOND),Map.entry(Items.NETHERITE_SPEAR,net.minecraft.world.item.ToolMaterial.NETHERITE)))check(h,CombatRules.damage(new ItemStack(pair.getKey()))==(pair.getKey()==Items.NETHERITE_SPEAR?8:2+pair.getValue().attackDamageBonus()),"Netherite thrust 8 and older native spear bonuses");
        for(Item weapon:List.of(Items.IRON_SPEAR,ModItems.FIRE_HARDENED_SPEAR,dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword"),dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("meteoric_iron_longsword"))){
            var old=new ItemStack(weapon);float updated=CombatRules.damage(old);var attrs=old.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);boolean sword=weapon==dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword")||weapon==dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("meteoric_iron_longsword");
            var legacy=attrs.withModifierAdded(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,updated-1-(weapon==dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("meteoric_iron_longsword")?4:sword?3:1),net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND).withModifierAdded(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.minecraft.resources.Identifier.parse("primitive_survival:sharpened_edge"),1,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND);
            old.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,legacy);old.set(ModComponents.SHARPENED_EDGE,7);old.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Preserved weapon"));old.setDamageValue(2);
            var ops=h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);var encoded=ItemStack.CODEC.encodeStart(ops,old).getOrThrow();var loaded=ItemStack.CODEC.parse(ops,encoded).getOrThrow();
            check(h,CombatRules.damage(loaded)==updated+1&&loaded.getDamageValue()==2&&loaded.getHoverName().getString().equals("Preserved weapon")&&loaded.get(ModComponents.SHARPENED_EDGE)==5,"Native saved attribute patches rebase the old base while retaining sharpening, wear and name");check(h,CombatRules.damage(loaded.copy().copy())==updated+1,"Repeated copying cannot apply the balance change twice");
        }h.succeed();
    }
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();return p;}
    private static List<ItemEntity> drops(GameTestHelper h,BlockPos at){return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(at).inflate(3));}
    @GameTest public void allGroundStonesFiberAndBranchesIgnoreRightClickAndRetainMiningLoot(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(at.below(),Blocks.GRASS_BLOCK.defaultBlockState(),2);
        for(var block:List.of(SurfaceResources.STONE,SurfaceResources.CHERT,SurfaceResources.SHALE,SurfaceResources.GRANITE,SurfaceResources.QUARTZITE,SurfaceResources.HORNFELS,SurfaceResources.BASALT,SurfaceResources.LIMESTONE,SurfaceResources.SANDSTONE,SurfaceResources.OBSIDIAN,SurfaceResources.SMALL_BRANCH,SurfaceResources.MEDIUM_BRANCH,SurfaceResources.LARGE_BRANCH,SurfaceResources.DRY_PLANT)){
            for(int rotation=0;rotation<8;rotation++){var state=block.defaultBlockState().setValue(PebbleBlock.ROTATION,rotation);h.getLevel().setBlock(at,state,2);int before=drops(h,at).stream().mapToInt(e->e.getItem().getCount()).sum();var result=state.useWithoutItem(h.getLevel(),p,new BlockHitResult(Vec3.atCenterOf(at),Direction.UP,at,false));check(h,result==InteractionResult.PASS&&h.getLevel().getBlockState(at)==state&&p.getInventory().isEmpty()&&drops(h,at).stream().mapToInt(e->e.getItem().getCount()).sum()==before,"Right-click cannot collect or change any orientation: "+block);}
            var expected=Block.getDrops(h.getLevel().getBlockState(at),h.getLevel(),at,null);int before=drops(h,at).stream().mapToInt(e->e.getItem().getCount()).sum();h.getLevel().destroyBlock(at,true);check(h,h.getLevel().isEmptyBlock(at)&&!expected.isEmpty()&&drops(h,at).stream().mapToInt(e->e.getItem().getCount()).sum()==before+expected.stream().mapToInt(ItemStack::getCount).sum(),"Breaking still yields exactly the existing ground-resource loot: "+block);
        }h.succeed();
    }
    private static ItemEntity reward(GameTestHelper h,ServerPlayer p,boolean full){
        var at=h.absolutePos(new BlockPos(2,2,2));for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){h.getLevel().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);h.getLevel().setBlock(at.offset(x,0,z),Blocks.WATER.defaultBlockState(),2);}p.setPos(at.getX()+.5,at.getY()+.1,at.getZ()+.5);p.setYRot(0);p.baseTick();p.baseTick();
        if(full)for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.SAND_SEPARATOR));MaterialPouch.get(p).setItem(0,new ItemStack(BlackSand.ITEM));
        ModItems.SAND_SEPARATOR.use(h.getLevel(),p,InteractionHand.MAIN_HAND);PanningRevisionGameTests.useTicks(p,39);p.getRandom().setSeed(PanningRevisionGameTests.ironSeed());PanningRevisionGameTests.useTicks(p,1);
        return drops(h,at).stream().filter(e->e.getItem().is(ModItems.IRON_SAND)).findFirst().orElseThrow();
    }
    @GameTest public void rewardStartsInWaterWithSmallInwardVelocityAndUsesNativePickup(GameTestHelper h){
        var p=player(h);var item=reward(h,p,false);var start=item.position();var motion=item.getDeltaMovement();check(h,h.getLevel().getFluidState(item.blockPosition()).is(FluidTags.WATER)&&motion.y>0&&motion.y<=.065&&motion.horizontalDistance()<=.045&&motion.dot(p.position().subtract(item.position()))>0,"Actual reward begins below the water surface with a small upward/playerward impulse");
        item.playerTouch(p);check(h,p.getInventory().getNonEquipmentItems().stream().noneMatch(s->s.is(ModItems.IRON_SAND)),"Brief visible emergence happens before normal pickup");for(int i=0;i<10;i++)item.tick();check(h,item.getY()>start.y,"Native water physics raises the real item");item.playerTouch(p);check(h,item.isRemoved()&&p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(ModItems.IRON_SAND)).mapToInt(ItemStack::getCount).sum()==1,"The native inventory pickup transfers the real item exactly once");h.succeed();
    }
    @GameTest public void fullInventoryKeepsTheRealRewardUntilSpaceExists(GameTestHelper h){
        var p=player(h);var item=reward(h,p,true);for(int i=0;i<12;i++)item.tick();item.playerTouch(p);check(h,!item.isRemoved()&&item.getItem().is(ModItems.IRON_SAND)&&item.getItem().getCount()==1,"Full inventory preserves the one real floating reward");p.getInventory().setItem(8,ItemStack.EMPTY);item.playerTouch(p);check(h,item.isRemoved()&&p.getInventory().getItem(8).is(ModItems.IRON_SAND)&&p.getInventory().getItem(8).getCount()==1,"Freeing space permits one native pickup without a duplicate reward");h.succeed();
    }
}
