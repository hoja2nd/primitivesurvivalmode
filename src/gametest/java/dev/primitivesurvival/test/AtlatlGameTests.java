package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.*;

public final class AtlatlGameTests {
    private static void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,Component.literal(message));}
    private static ServerPlayer player(GameTestHelper h){return (ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);}
    private static JavelinEntity launch(GameTestHelper h,ServerPlayer p,ItemStack launcher){
        p.setItemInHand(InteractionHand.MAIN_HAND,launcher);p.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,2))));
        check(h,launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71980),"Charged release fires");
        return h.getLevel().getEntitiesOfClass(JavelinEntity.class,p.getBoundingBox().inflate(2)).stream()
            .filter(e->Objects.equals(e.getPickupItemStackOrigin().get(ModComponents.JAVELIN_TOKEN),launcher.get(ModComponents.JAVELIN_TOKEN))).findFirst().orElseThrow();
    }
    @GameTest public void atlatlNeedsKnifeAndSevenRecipesConsumeThreeFeathers(GameTestHelper h){
        var p=player(h);p.getInventory().setItem(0,new ItemStack(ModItems.THICK_BRANCH));
        HandCrafting.select(p,"primitive_survival:atlatl");check(h,!HandCrafting.craft(p,"primitive_survival:atlatl",1,Map.of()).startsWith("crafted"),"Carving requires a knife");
        p.getInventory().setItem(1,new ItemStack(ModItems.IRON_KNIFE));HandCrafting.select(p,"primitive_survival:atlatl");
        check(h,HandCrafting.craft(p,"primitive_survival:atlatl",1,Map.of()).equals("crafted:1"),"Knife and one thick branch make one atlatl");
        check(h,p.getInventory().getItem(1).getDamageValue()==1,"Knife wears once");
        check(h,Javelins.ITEMS.keySet().equals(Set.of("wooden","fire_hardened","stone","obsidian","iron","netherite","bronze")),"All seven spear types are supported");
        for(var entry:Javelins.ITEMS.entrySet()){
            var q=player(h);var bag=MaterialPouch.get(q);var spear=new ItemStack(entry.getValue().spear());spear.setDamageValue(2);
            spear.set(DataComponents.CUSTOM_NAME,Component.literal("My spear"));spear.set(ModComponents.RESIN_COATED,true);
            var expected=spear.copy();
            bag.setItem(0,new ItemStack(ModItems.ATLATL));bag.setItem(1,new ItemStack(ModItems.ROPE));bag.setItem(2,new ItemStack(ModItems.RESIN));
            bag.setItem(3,new ItemStack(Items.FEATHER,3));bag.setItem(4,spear);
            String recipe="primitive_survival:"+entry.getKey()+"_javelin";HandCrafting.select(q,recipe);
            check(h,HandCrafting.craft(q,recipe,1,Map.of(),false).equals("crafted:1"),"Named spear recipe crafts: "+recipe);
            var result=q.inventoryMenu.getCarried();check(h,result.is(entry.getValue()),"Exact named javelin output");
            var payload=Javelins.payload(result);check(h,ItemStack.isSameItemSameComponents(payload,expected),"Payload preserves ID, damage, custom name and coating");
            check(h,bag.items.stream().allMatch(ItemStack::isEmpty),"Exactly all five ingredients and three feathers consumed");
        }h.succeed();
    }
    @GameTest public void chargeReleaseAndRecoveryMoveExactlyOnePayload(GameTestHelper h){
        var p=player(h);var launcher=new ItemStack(Javelins.ITEMS.get("wooden"));p.setItemInHand(InteractionHand.MAIN_HAND,launcher);
        check(h,!launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71999)&&!Javelins.payload(launcher).isEmpty(),"Too-short release keeps the spear");
        var projectile=launch(h,p,launcher);String token=launcher.get(ModComponents.JAVELIN_TOKEN);
        check(h,Javelins.payload(launcher).isEmpty()&&!launcher.has(DataComponents.CHARGED_PROJECTILES)&&token!=null,"Flight leaves an empty atlatl model");
        check(h,!launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71980),"Cannot fire twice while payload is away");
        projectile.setNoPhysics(true);projectile.shakeTime=0;projectile.playerTouch(p);
        check(h,projectile.isRemoved()&&Javelins.payload(launcher).is(Items.WOODEN_SPEAR)&&!launcher.has(ModComponents.JAVELIN_TOKEN),"Pickup restores the same launcher and its loaded icon");
        projectile.playerTouch(p);check(h,p.getInventory().getNonEquipmentItems().stream().noneMatch(s->s.is(Items.WOODEN_SPEAR)),"Repeated pickup cannot duplicate a loose spear");h.succeed();
    }
    @GameTest public void pairingDoesNotLoadWrongLauncherAndAmmoCanBeRecoveredFirst(GameTestHelper h){
        var p=player(h);var launcher=new ItemStack(Javelins.ITEMS.get("stone"));var projectile=launch(h,p,launcher);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);var stranger=player(h);var wrong=new ItemStack(Javelins.ITEMS.get("stone"));
        wrong.remove(DataComponents.CHARGED_PROJECTILES);wrong.set(ModComponents.JAVELIN_TOKEN,"another-shot");stranger.setItemInHand(InteractionHand.MAIN_HAND,wrong);
        projectile.setNoPhysics(true);projectile.shakeTime=0;projectile.playerTouch(stranger);
        check(h,projectile.isRemoved()&&Javelins.payload(wrong).isEmpty(),"A different launcher's token never matches");
        check(h,stranger.getInventory().getNonEquipmentItems().stream().anyMatch(s->s.is(ModItems.STONE_SPEAR)&&s.has(ModComponents.JAVELIN_TOKEN)),"Physical spear still recoverable without its launcher");
        MaterialPouch.get(stranger).setItem(0,launcher);Javelins.reunite(stranger);
        check(h,Javelins.payload(launcher).is(ModItems.STONE_SPEAR)&&Javelins.payload(wrong).isEmpty(),"Later acquiring the paired launcher reloads it in the pouch");
        check(h,stranger.getInventory().getNonEquipmentItems().stream().noneMatch(s->s.is(ModItems.STONE_SPEAR)),"Recovered loose spear consumed exactly once");h.succeed();
    }
    @GameTest public void fullInventoryStillReloadsPairedAtlatlAndSaveKeepsPayload(GameTestHelper h){
        var p=player(h);var launcher=new ItemStack(Javelins.ITEMS.get("obsidian"));var original=Javelins.payload(launcher);
        original.setDamageValue(3);original.set(DataComponents.CUSTOM_NAME,Component.literal("Saved spear"));Javelins.load(launcher,original);
        var projectile=launch(h,p,launcher);original.setDamageValue(4);original.set(ModComponents.JAVELIN_HALF_WEAR,1);
        var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());projectile.saveWithoutId(out);
        var loaded=Javelins.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);loaded.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));projectile.discard();
        for(int i=1;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.DIRT,64));
        loaded.setNoPhysics(true);loaded.shakeTime=0;loaded.playerTouch(p);
        check(h,loaded.isRemoved()&&ItemStack.isSameItemSameComponents(Javelins.payload(launcher),original),"Entity save/reload preserves pairing and full-inventory pickup restores original spear");h.succeed();
    }
    @GameTest(maxTicks=120) public void projectileActuallyLodgesInBlockAndRemainsRecoverable(GameTestHelper h){
        var p=player(h);var launcher=new ItemStack(Javelins.ITEMS.get("iron"));var projectile=launch(h,p,launcher);
        var wall=h.absolutePos(new BlockPos(2,2,6));for(int x=-1;x<=1;x++)for(int y=0;y<4;y++)h.getLevel().setBlock(wall.offset(x,y,0),Blocks.STONE.defaultBlockState(),2);
        projectile.setDeltaMovement(0,0,1);
        h.startSequence().thenIdle(15).thenExecute(()->{
            check(h,projectile.lodged()&&!projectile.isRemoved(),"Real collision lodges the thrown spear in the stone wall");
            projectile.shakeTime=0;projectile.playerTouch(p);check(h,projectile.isRemoved()&&Javelins.payload(launcher).is(Items.IRON_SPEAR),"Lodged spear physically picked up");
        }).thenSucceed();
    }
    @GameTest public void woodenSpearSpeedMatchesAndIronHammerMinesStoneAndOre(GameTestHelper h){
        var wood=new ItemStack(Items.WOODEN_SPEAR);var fire=new ItemStack(ModItems.FIRE_HARDENED_SPEAR);
        check(h,wood.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND)==fire.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND),"Exact matching wooden spear attack speed");
        check(h,wood.get(DataComponents.ATTACK_ANIMATION).duration()==fire.get(DataComponents.ATTACK_ANIMATION).duration(),"Exact matching jab animation duration");
        var p=player(h);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.IRON_HAMMER));var world=h.getLevel();
        for(var block:List.of(Blocks.STONE,Blocks.IRON_ORE,Blocks.GOLD_ORE,dev.primitivesurvival.world.Geology.ROCKS.get("obsidian"))){
            var pos=h.absolutePos(new BlockPos(2,2,2));world.setBlock(pos,block.defaultBlockState(),3);
            check(h,SurvivalRules.canBreak(p,block.defaultBlockState())&&p.getMainHandItem().isCorrectToolForDrops(block.defaultBlockState()),"Iron hammer is a permitted iron-tier mining tool: "+block);
            check(h,p.gameMode.destroyBlock(pos),"Actual survival block destruction with iron hammer");
        }
        var drops=world.getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(new BlockPos(2,2,2))).inflate(3));
        check(h,drops.stream().anyMatch(e->e.getItem().is(ModItems.HEMATITE))&&drops.stream().anyMatch(e->e.getItem().is(Items.GOLD_NUGGET)),"Retired native iron ore yields hematite; gold yields a nugget");
        check(h,p.getMainHandItem().getDamageValue()==4,"Mining wears the hammer once per block");h.succeed();
    }
    @GameTest(maxTicks=120) public void entityHitDamagesOnceAndSpearCanStillBePickedUp(GameTestHelper h){
        var p=player(h);var launcher=new ItemStack(Javelins.ITEMS.get("iron"));var projectile=launch(h,p,launcher);
        var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,5))));h.getLevel().addFreshEntity(cow);
        projectile.setPos(cow.getX(),cow.getY()+.5,cow.getZ()-2);projectile.setDeltaMovement(0,0,1);
        h.startSequence().thenIdle(6).thenExecute(()->{
            check(h,cow.getHealth()<cow.getMaxHealth()&&!projectile.isRemoved(),"Entity impact damages the target without destroying the reusable spear");
            projectile.setNoPhysics(true);projectile.shakeTime=0;projectile.playerTouch(p);
            check(h,projectile.isRemoved()&&Javelins.payload(launcher).is(Items.IRON_SPEAR),"Entity-hit spear returns to its atlatl");cow.discard();
        }).thenSucceed();
    }
    @GameTest public void allSpearsGainOneMeleeDamage(GameTestHelper h){
        Item[] spears={Items.WOODEN_SPEAR,ModItems.FIRE_HARDENED_SPEAR,ModItems.STONE_SPEAR,ModItems.OBSIDIAN_SPEAR,Items.IRON_SPEAR};
        float[] expected={3,4,5,8,7};
        for(int i=0;i<spears.length;i++)check(h,CombatRules.damage(new ItemStack(spears[i]))==expected[i],"Exact spear attack damage: "+spears[i]);
        for(var pair:List.of(List.of(ModItems.STONE_SPEAR,ModItems.STONE_KNIFE),List.of(ModItems.OBSIDIAN_SPEAR,ModItems.OBSIDIAN_KNIFE),List.of(Items.IRON_SPEAR,ModItems.IRON_KNIFE)))
            check(h,CombatRules.damage(new ItemStack(pair.get(0)))==CombatRules.damage(new ItemStack(pair.get(1)))+(pair.get(0)==ModItems.STONE_SPEAR?1:2),"Spear exceeds its material's knife damage by one");
        check(h,new ItemStack(Items.WOODEN_SPEAR).getMaxDamage()==15&&new ItemStack(ModItems.FIRE_HARDENED_SPEAR).getMaxDamage()==24,"Wooden durability is preserved");
        var iron=new ItemStack(Items.IRON_SPEAR);
        check(h,iron.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND)==1.0F/.95F,"Native iron attack speed preserved exactly");
        check(h,iron.get(DataComponents.ATTACK_ANIMATION).duration()==19&&iron.has(DataComponents.KINETIC_WEAPON),"Native iron jab and charge mechanics preserved");
        h.succeed();
    }
    @GameTest(maxTicks=160) public void allFullyChargedJavelinsDealFourTimesDamageAtLowAndHighVelocity(GameTestHelper h){
        var p=player(h);var currentCow=new AtomicReference<LivingEntity>();var currentProjectile=new AtomicReference<JavelinEntity>();
        var currentLauncher=new AtomicReference<ItemStack>();var sequence=h.startSequence();
        String[] kinds={"wooden","fire_hardened","stone","obsidian","iron","netherite","bronze"};float[] expected={12,16,20,32,28,32,24};
        for(int index=0;index<kinds.length;index++)for(float speed:new float[]{.4F,3F}){
            String kind=kinds[index];float damage=expected[index];
            sequence.thenExecute(()->{
                var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setNoAi(true);cow.setNoGravity(true);
                cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);cow.setHealth(100);
                cow.setPos(Vec3.atCenterOf(h.absolutePos(new BlockPos(2,2,5))));h.getLevel().addFreshEntity(cow);currentCow.set(cow);
                var launcher=new ItemStack(Javelins.ITEMS.get(kind));currentLauncher.set(launcher);var projectile=launch(h,p,launcher);
                projectile.setNoGravity(true);projectile.setPos(cow.getX(),cow.getY()+.5,cow.getZ()-2);projectile.setDeltaMovement(0,0,speed);currentProjectile.set(projectile);
            }).thenIdle(8).thenExecute(()->{
                var cow=currentCow.get();var projectile=currentProjectile.get();
                check(h,Math.abs(cow.getMaxHealth()-cow.getHealth()-damage)<.001,"Exact fully charged impact damage at velocity "+speed+": "+kind+" expected="+damage+" actual="+(cow.getMaxHealth()-cow.getHealth()));
                check(h,!projectile.isRemoved(),"The spear survives its impact");
                projectile.setNoPhysics(true);projectile.shakeTime=0;projectile.playerTouch(p);
                check(h,projectile.isRemoved()&&!Javelins.payload(currentLauncher.get()).isEmpty(),"Every spear still recovers into its launcher");cow.discard();
            });
        }
        sequence.thenSucceed();
    }
    @GameTest public void javelinWearIsOneAndHalfOfJabsAndSurvivesRecoveryAndSave(GameTestHelper h){
        var p=player(h);var dummy=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
        for(var entry:Javelins.ITEMS.entrySet()){
            var jab=new ItemStack(entry.getValue().spear());jab.postHurtEnemy(dummy,p);int oneJab=jab.getDamageValue();
            check(h,oneJab==1,"Actual native jab consumes one durability: "+entry.getKey());
            var launcher=new ItemStack(entry.getValue());
            for(int shot=1;shot<=2;shot++){
                var projectile=launch(h,p,launcher);var payload=projectile.getPickupItemStackOrigin();
                check(h,payload.getDamageValue()==(shot*oneJab*3)/2&&payload.getOrDefault(ModComponents.JAVELIN_HALF_WEAR,0)==shot%2,"Confirmed throw carries exact cumulative1.5x jab wear: "+entry.getKey());
                var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());projectile.saveWithoutId(saved);
                var restored=Javelins.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);restored.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved.buildResult()));projectile.discard();
                restored.setNoPhysics(true);restored.shakeTime=0;restored.playerTouch(p);
                check(h,restored.isRemoved()&&Javelins.payload(launcher).getDamageValue()==(shot*3)/2,"Save and physical pickup preserve payload wear");
                check(h,launcher.getItem().isBarVisible(launcher)&&launcher.getBarWidth()==Javelins.payload(launcher).getBarWidth(),"Launcher shows its actual loaded spear durability");
            }
        }h.succeed();
    }
    @GameTest public void cancelledCreativeAndResinThrowsRespectNativeWearRules(GameTestHelper h){
        var p=player(h);var launcher=new ItemStack(Javelins.ITEMS.get("iron"));p.setItemInHand(InteractionHand.MAIN_HAND,launcher);
        check(h,!launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71999)&&Javelins.payload(launcher).getDamageValue()==0&&!Javelins.payload(launcher).has(ModComponents.JAVELIN_HALF_WEAR),"Short charge spends no wear or half unit");
        var creative=(ServerPlayer)h.makeMockServerPlayer(GameType.CREATIVE);var dart=launch(h,creative,launcher);check(h,dart.getWeaponItem().getDamageValue()==0&&!dart.getWeaponItem().has(ModComponents.JAVELIN_HALF_WEAR),"Creative throws spend no wear");dart.discard();
        launcher=new ItemStack(Javelins.ITEMS.get("stone"));var coated=Javelins.payload(launcher);coated.set(ModComponents.RESIN_COATED,true);Javelins.load(launcher,coated);
        for(int i=0;i<4;i++){var thrown=launch(h,p,launcher);thrown.setNoPhysics(true);thrown.shakeTime=0;thrown.playerTouch(p);}
        check(h,Javelins.payload(launcher).getDamageValue()==6,"Retired resin flags cannot halve the existing six native throw-wear units");
        var worn=Javelins.payload(launcher);worn.setDamageValue(worn.getMaxDamage()-1);Javelins.load(launcher,worn);
        check(h,!launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71980)&&!Javelins.payload(launcher).isEmpty(),"Near-broken spears follow native trident refusal without disappearing or duplicating");h.succeed();
    }
    @GameTest public void javelinTooltipUsesExactFourTimesMaximumDamage(GameTestHelper h){
        float[] values={12,16,20,32,28,32,24};int i=0;
        for(var item:Javelins.ITEMS.values()){
            var launcher=new ItemStack(item);float damage=JavelinItem.impactDamage(launcher);
            check(h,damage==values[i++]&&damage==CombatRules.damage(Javelins.payload(launcher))*4,"Displayed ranged damage matches the same payload formula as actual impact");
            var lines=new ArrayList<Component>();item.appendHoverText(launcher,Item.TooltipContext.of(h.getLevel()),net.minecraft.world.item.component.TooltipDisplay.DEFAULT,lines::add,TooltipFlag.NORMAL);
            check(h,lines.stream().anyMatch(c->c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t&&t.getKey().equals("primitive.javelin.impact_damage")&&t.getArgs()[0].equals(net.minecraft.world.item.component.ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(damage))),"Actual hover tooltip includes the fully charged maximum impact value");
            check(h,!launcher.getOrDefault(DataComponents.TOOLTIP_DISPLAY,net.minecraft.world.item.component.TooltipDisplay.DEFAULT).shows(DataComponents.CHARGED_PROJECTILES),"Native nested spear melee stats do not masquerade as the javelin's ranged damage");
            launcher.remove(DataComponents.CHARGED_PROJECTILES);check(h,JavelinItem.impactDamage(launcher)==0&&!item.isBarVisible(launcher),"An empty launcher has no imaginary spear damage or wear bar");
        }h.succeed();
    }
}
