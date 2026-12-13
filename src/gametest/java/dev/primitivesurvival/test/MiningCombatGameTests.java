package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.world.Geology;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
public final class MiningCombatGameTests {
    private void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    @GameTest public void stoneHammerReplacesPickaxeAndHarvestsHematite(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var ore=Geology.ORES.get("hematite_ore").defaultBlockState();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_HAMMER));
        check(h,!BuiltInRegistries.ITEM.containsKey(Identifier.parse("primitive_survival:stone_pickaxe"))&&!RecipeCatalog.all().containsKey("primitive_survival:stone_pickaxe")&&!RecipeCatalog.all().containsKey("primitive_survival:resin_coating/minecraft/stone_pickaxe"),"Removed stone pickaxe has neither mod registry nor book/coating recipe");
        CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(),false,h.getLevel().registryAccess());
        check(h,CreativeModeTabs.allTabs().stream().noneMatch(tab->tab.getDisplayItems().stream().anyMatch(s->s.is(Items.STONE_PICKAXE))||tab.getSearchTabDisplayItems().stream().anyMatch(s->s.is(Items.STONE_PICKAXE))),"Removed stone pickaxe is absent from all creative tabs and searches");
        check(h,CreativeModeTabs.searchTab().getDisplayItems().stream().anyMatch(s->s.is(ModItems.STONE_HAMMER))&&CreativeModeTabs.searchTab().getDisplayItems().stream().anyMatch(s->s.is(Items.IRON_PICKAXE)),"Stone hammer and iron pickaxe remain available in creative search");
        check(h,SurvivalRules.canBreak(p,ore)&&p.getMainHandItem().isCorrectToolForDrops(ore)&&ToolFunctions.of(p.getMainHandItem()).contains("stone_hammer"),"Stone hammer can mine hematite and serve as a stone striking tool");
        var pos=h.absolutePos(new BlockPos(1,2,1));check(h,Block.getDrops(ore,h.getLevel(),pos,null,p,p.getMainHandItem()).stream().anyMatch(s->s.is(ModItems.HEMATITE)),"Hematite mining yields actual hematite material");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.STONE_PICKAXE));check(h,!SurvivalRules.canBreak(p,ore),"Vanilla stone pickaxe cannot bypass the current iron-only pickaxe path");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_PICKAXE));check(h,SurvivalRules.canBreak(p,ore),"Iron pickaxe mines hematite");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.STONE_HAMMER));check(h,SurvivalRules.canBreak(p,Blocks.DIAMOND_ORE.defaultBlockState()),"Stone hammer now fractures diamond-bearing kimberlite independently of the native iron-tier tag");h.succeed();
    }
    @GameTest public void attackStatsRangesAndReducedKnockbackApplyToActualComponents(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);p.setPos(0,5,0);float bareReach=AttackRange.defaultFor(p).effectiveMaxRange(p);
        for(var item:new Item[]{ModItems.CHERT_PEBBLE,ModItems.SHALE_PEBBLE,ModItems.GRANITE_PEBBLE,ModItems.QUARTZITE_PEBBLE,ModItems.CHERT_FLAKE}){
            var stack=new ItemStack(item);var stats=stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
            check(h,stats.compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)>=2&&stats.compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND)>0,"Pebbles and flakes have functional attack damage and speed");
            check(h,p.getAttackRangeWith(stack).effectiveMaxRange(p)==bareReach,"Pebble and flake attack range exactly equals bare hands");
        }
        var near=new AABB(3.2,p.getEyeY()-.1,-.1,3.3,p.getEyeY()+.1,.1);var far=new AABB(4.2,p.getEyeY()-.1,-.1,4.3,p.getEyeY()+.1,.1);
        check(h,!p.isWithinAttackRange(new ItemStack(ModItems.CHERT_FLAKE),near,0)&&p.isWithinAttackRange(new ItemStack(ModItems.STONE_KNIFE),near,0),"Knife reaches an actual hitbox beyond bare-hand range");
        check(h,!p.isWithinAttackRange(new ItemStack(ModItems.STONE_HAMMER),far,0)&&p.isWithinAttackRange(new ItemStack(Items.STONE_SPEAR),far,0),"Spear reaches beyond handled tools");
        var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);h.getLevel().addFreshEntity(target);target.setOnGround(true);target.setDeltaMovement(Vec3.ZERO);target.knockback(.4,1,0,target.damageSources().generic(),1,false);
        check(h,Math.abs(target.getDeltaMovement().x+.2)<.00001&&Math.abs(target.getDeltaMovement().y-.2)<.00001,"Default horizontal and vertical knockback is halved on the actual entity");h.succeed();
    }
}
