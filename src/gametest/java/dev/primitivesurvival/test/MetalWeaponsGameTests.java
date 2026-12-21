package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class MetalWeaponsGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static Item item(String name){return MetalWeapons.ITEMS.get(name);}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    @GameTest public void allThreeLongswordsKeepCombatComponentsWithNewForgeAndBladeAssemblyRoutes(GameTestHelper h){
        for(String metal:List.of("bronze","iron","meteoric_iron")){var result=new ItemStack(item(metal+"_longsword"));var row=RecipeCatalog.all().get("primitive_survival:weapons/"+metal+"_longsword");check(h,row.get("station").getAsString().equals(metal.equals("meteoric_iron")?"hand":"large_hearth"),"Complete iron/bronze swords require the hearth; meteoric sword assembles from its blade");check(h,result.is(ItemTags.SWORDS)&&CombatRules.damage(result)==(metal.equals("bronze")?7:metal.equals("meteoric_iron")?9:8),"Requested meteoric damage and Native sword tags");check(h,result.get(DataComponents.ATTACK_RANGE).maxReach()>new ItemStack(ModItems.IRON_KNIFE).get(DataComponents.ATTACK_RANGE).maxReach(),"Longsword retains longer reach");if(metal.equals("meteoric_iron"))check(h,result.getRarity()==Rarity.EPIC,"Meteoric rarity retained");}h.succeed();
    }
    @GameTest public void onlyMetalBladedWeaponsCanBeSharpened(GameTestHelper h){
        for(var metal:List.of("copper","golden","diamond"))for(var type:List.of("axe","spear")) {
            String id="minecraft:"+metal+"_"+type;
            check(h,!Sharpening.eligible(new ItemStack(RecipeCatalog.item(id)))&&!RecipeCatalog.all().containsKey("primitive_survival:sharpening/"+id.replace(':','/')),"Unsupported native tool is absent from sharpening and cannot be sharpened: "+id);
        }
        for(var it:List.of(ModItems.STONE_KNIFE,ModItems.OBSIDIAN_KNIFE,ModItems.STONE_AXE,ModItems.OBSIDIAN_AXE,ModItems.STONE_SPEAR,ModItems.OBSIDIAN_SPEAR,Items.WOODEN_SPEAR,ModItems.IRON_HAMMER,Items.IRON_PICKAXE))check(h,!Sharpening.eligible(new ItemStack(it)),"Stone/obsidian/wood and nonblade tools never qualify");
        for(var it:List.of(ModItems.NETHERITE_KNIFE,Items.NETHERITE_AXE,Items.NETHERITE_SPEAR,item("netherite_longsword"),ModItems.IRON_KNIFE,Items.IRON_AXE,Items.IRON_SPEAR,item("bronze_knife"),item("bronze_longsword"),item("iron_longsword"),item("meteoric_iron_longsword"),MeteoricIron.ITEMS.get("meteoric_iron_knife")))check(h,Sharpening.eligible(new ItemStack(it)),"Metal daggers/swords/axes/spears qualify");h.succeed();
    }
    @GameTest public void scatteredNativeTransactionPreservesComponentsAndDoesNotStack(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();var raw=new ItemStack(ModItems.IRON_KNIFE);raw.setDamageValue(7);raw.set(DataComponents.CUSTOM_NAME,Component.literal("my old dagger"));var original=raw.copy();
        grid.setItem(8,raw);grid.setItem(1,new ItemStack(Minerals.WHETSTONE,3));HandCrafting.refresh(p);String id="primitive_survival:sharpening/primitive_survival/iron_knife";
        check(h,HandCrafting.selected(p).equals(id)&&HandCrafting.craft(p,id,64,Map.of(),false).equals("crafted:1"),"Scattered hand grid selects and commits one actual sharpen");
        var finished=p.inventoryMenu.getCarried();check(h,CombatRules.damage(finished)==CombatRules.damage(original)+1&&finished.getDamageValue()==7&&finished.getHoverName().getString().equals("my old dagger"),"Adds exactly one damage without repairing or renaming weapon");
        check(h,Sharpening.remaining(finished)==25&&grid.getItem(1).getCount()==3&&grid.getItem(1).getOrDefault(ModComponents.POLISH_WEAR,0)==1,"Ten percent native durability edge, only one stone wear, stack retained");
        grid.setItem(8,finished);p.inventoryMenu.setCarried(ItemStack.EMPTY);HandCrafting.refresh(p);check(h,p.inventoryMenu.getResultSlot().getItem().isEmpty()&&!HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1"),"A full edge gives no duplicate preview or stacking bonus");
        finished.hurtAndBreak(3,h.getLevel(),p,ignored->{});check(h,Sharpening.remaining(finished)==22,"Real native wear consumes edge");
        check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1"),"Partly dulled edge can be refreshed");check(h,CombatRules.damage(p.inventoryMenu.getCarried())==CombatRules.damage(original)+1&&Sharpening.remaining(p.inventoryMenu.getCarried())==25,"Refreshing restores duration, never stacks damage");h.succeed();
    }
    @GameTest public void nativeWearExpiresEdgeExactlyAndRepairDoesNotRestoreIt(GameTestHelper h){
        var p=player(h);var raw=new ItemStack(Items.IRON_AXE);var attrs=raw.get(DataComponents.ATTRIBUTE_MODIFIERS);var sharp=Sharpening.finish(raw);int total=Sharpening.remaining(sharp);
        sharp.hurtAndBreak(total-1,h.getLevel(),p,ignored->{});check(h,Sharpening.remaining(sharp)==1&&CombatRules.damage(sharp)==CombatRules.damage(raw)+1,"Bonus persists to the last actual durability unit");
        sharp.setDamageValue(0);check(h,Sharpening.remaining(sharp)==1,"Repair does not create fresh edge life");sharp.hurtAndBreak(1,h.getLevel(),p,ignored->{});
        check(h,Sharpening.remaining(sharp)==0&&CombatRules.damage(sharp)==CombatRules.damage(raw)&&sharp.get(DataComponents.ATTRIBUTE_MODIFIERS).equals(attrs),"Only sharpening modifier disappears; original native axe damage/speed intact");
        var stone=new ItemStack(Minerals.WHETSTONE,3);stone.set(ModComponents.POLISH_WEAR,77);var active=stone.split(1);check(h,active.getOrDefault(ModComponents.POLISH_WEAR,0)==77&&!stone.has(ModComponents.POLISH_WEAR),"Native split moves wear onto one active stone without duplication");h.succeed();
    }
    @GameTest public void failedSharpeningPreservesEverythingAndStoneCanExhaust(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();grid.setItem(0,new ItemStack(item("iron_longsword")));var stone=new ItemStack(Minerals.WHETSTONE,2);stone.set(ModComponents.POLISH_WEAR,4095);grid.setItem(8,stone);HandCrafting.refresh(p);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));String id="primitive_survival:sharpening/primitive_survival/iron_longsword";
        var before=grid.getItem(0).copy();check(h,!HandCrafting.craft(p,id,1,Map.of(),true).equals("crafted:1")&&ItemStack.matches(before,grid.getItem(0))&&grid.getItem(8).getOrDefault(ModComponents.POLISH_WEAR,0)==4095,"Full output rolls back gear and stone");
        check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1")&&grid.getItem(8).getCount()==1&&!grid.getItem(8).has(ModComponents.POLISH_WEAR),"Successful 4096th finish consumes one stone and exposes fresh next one");h.succeed();
    }
    @GameTest public void retiredResinFlagsDoNotReduceDurabilityOrSharpeningWear(GameTestHelper h){
        var p=player(h);var raw=new ItemStack(ModItems.IRON_KNIFE);raw.set(ModComponents.RESIN_COATED,true);var sharp=Sharpening.finish(raw);int before=Sharpening.remaining(sharp);
        sharp.hurtAndBreak(1,h.getLevel(),p,ignored->{});check(h,sharp.getDamageValue()==1&&Sharpening.remaining(sharp)==before-1,"Retired resin flags do not protect durability or edge life");
        sharp.hurtAndBreak(1,h.getLevel(),p,ignored->{});check(h,sharp.getDamageValue()==2&&Sharpening.remaining(sharp)==before-2,"Every actual wear unit consumes an edge unit");h.succeed();
    }
    @GameTest public void meteoricFinishAndSharpeningCommuteAndPersistInNativeContainer(GameTestHelper h){
        var raw=new ItemStack(item("meteoric_iron_longsword"));raw.setDamageValue(9);raw.set(DataComponents.CUSTOM_NAME,Component.literal("kept"));
        var a=Sharpening.finish(MeteoricFinish.finish(raw));var b=MeteoricFinish.finish(Sharpening.finish(raw));check(h,ItemStack.isSameItemSameComponents(a,b)&&a.hasFoil()&&a.getDamageValue()==9&&a.getRarity()==Rarity.EPIC,"Sharpening and acid etching preserve each other in either order");
        var at=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var be=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);be.setItem(9,a);var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var loaded=(FacilityBlockEntity)BlockEntity.loadStatic(at,be.getBlockState(),tag,h.getLevel().registryAccess());check(h,ItemStack.isSameItemSameComponents(a,loaded.getItem(9)),"Native saved container codecs retain edge, attributes, etch, glint, damage, name");h.succeed();
    }
    @GameTest public void nativeLongswordSweepsButDaggerDoesNot(GameTestHelper h){
        var p=player(h);p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(1,2,0)));p.setOnGround(true);
        for(boolean sword:List.of(false,true)){
            var main=h.spawn(EntityTypes.IRON_GOLEM,new BlockPos(1,2,2));var nearby=h.spawn(EntityTypes.IRON_GOLEM,new BlockPos(2,2,2));main.setNoAi(true);nearby.setNoAi(true);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(sword?item("iron_longsword"):ModItems.IRON_KNIFE));for(int i=0;i<30;i++)p.doTick();p.setOnGround(true);p.setSprinting(false);p.setSpeed(.1F);p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);PrimitiveSurvival.LOGGER.info("PRIMITIVE_SWEEP_FIXTURE sword={} charge={} speed={} known={} ground={}",sword,p.getAttackStrengthScale(0),p.getSpeed(),p.getKnownMovement(),p.onGround());p.attack(main);
            check(h,main.getHealth()<main.getMaxHealth(),"Native charged attack actually damages primary target");check(h,sword?nearby.getHealth()<nearby.getMaxHealth():nearby.getHealth()==nearby.getMaxHealth(),"Native sword tag alone enables secondary sweep damage, dagger stays single target");main.discard();nearby.discard();
        }h.succeed();
    }
}
