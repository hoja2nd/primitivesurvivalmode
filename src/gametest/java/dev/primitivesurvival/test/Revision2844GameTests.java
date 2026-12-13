package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.entities.Wildlife;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class Revision2844GameTests {
    static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,why);}
    static final List<String> KINDS=List.of("wooden","fire_hardened","stone","obsidian","bronze","iron");
    static final float[] MAX={12,16,20,32,24,28};
    static JavelinEntity fire(GameTestHelper h,ServerPlayer p,String kind,int ticks,LivingEntity target,boolean save){
        p.setPos(h.absoluteVec(new Vec3(1,180,1)));p.setDeltaMovement(Vec3.ZERO);p.setYRot(0);p.setXRot(0);
        var launcher=new ItemStack(Javelins.ITEMS.get(kind));p.setItemInHand(InteractionHand.MAIN_HAND,launcher);
        check(h,launcher.getItem().releaseUsing(launcher,h.getLevel(),p,72000-ticks),"Real charged release: "+kind+" "+ticks);
        var dart=h.getLevel().getEntitiesOfClass(JavelinEntity.class,p.getBoundingBox().inflate(5)).stream().filter(e->Objects.equals(e.getWeaponItem().get(ModComponents.JAVELIN_TOKEN),launcher.get(ModComponents.JAVELIN_TOKEN))).findFirst().orElseThrow();
        if(save){var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());dart.saveWithoutId(out);dart.discard();var restored=Javelins.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);restored.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));h.getLevel().addFreshEntity(restored);dart=restored;}
        check(h,dart.chargeTicks()==ticks,"Entity save/load retains the actual launch charge");
        dart.setNoGravity(true);dart.setPos(target.getX(),target.getY()+target.getBbHeight()*.45,target.getZ()-2);dart.setDeltaMovement(0,0,3*net.minecraft.world.item.BowItem.getPowerForTime(ticks));
        for(int i=0;i<9&&target.getHealth()==1000;i++)dart.tick();
        check(h,target.getHealth()<1000,"Actual native swept collision damages the target");return dart;
    }
    @GameTest(maxTicks=120) public void actualChargedProjectilesMeasureArmorAndAnimalThresholds(GameTestHelper h)throws Exception{
        var root=new JsonObject();var armor=new JsonArray();var animals=new JsonArray();var p=Revision2836GameTests.player(h);int shots=0;
        for(String metal:List.of("none","gold","brass","bronze","iron","meteoric_iron"))for(int k=0;k<KINDS.size();k++)for(int ticks:new int[]{8,14,20}){
            var target=Revision2836GameTests.player(h);target.setPos(h.absoluteVec(new Vec3(1,180,4)));h.getLevel().addNewPlayer(target);if(!metal.equals("none"))Revision2836GameTests.equip(target,metal,true,true);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);target.setHealth(1000);target.setInvulnerableTime(0);target.damageCooldownTime=0;
            var dart=fire(h,p,KINDS.get(k),ticks,target,true);float actual=1000-target.getHealth();float raw=MAX[k]*(ticks==8?.6F:ticks==14?.8F:1);
            float expected=net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(target,raw,target.damageSources().trident(dart,p),target.getArmorValue(),(float)target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            if(!metal.equals("none")&&!metal.equals("gold"))expected*=k==3?.6F:k==2?.9F:1;
            check(h,Math.abs(actual-expected)<.0002,"Independent native mitigation plus one material factor: "+KINDS.get(k)+" "+metal+" "+ticks+" actual="+actual+" expected="+expected);
            var row=new JsonObject();row.addProperty("armor",metal);row.addProperty("material",KINDS.get(k));row.addProperty("chargeTicks",ticks);row.addProperty("raw",raw);row.addProperty("damage",actual);row.addProperty("hits20HP",(int)Math.ceil(20/(double)actual));armor.add(row);dart.discard();target.discard();shots++;
        }
        var types=new LinkedHashMap<String,EntityType<? extends LivingEntity>>();for(String id:List.of("cow","pig","sheep","chicken","rabbit","goat","polar_bear","wolf"))types.put("minecraft:"+id,(EntityType<? extends LivingEntity>)BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id)));
        for(String id:List.of("deer","mouflon","boar","bear","aurochs"))types.put("primitive_survival:"+id,Wildlife.TYPES.get(id));
        for(var type:types.entrySet())for(int k=0;k<KINDS.size();k++)for(int ticks:new int[]{8,14,20}){
            var target=type.getValue().create(h.getLevel(),EntitySpawnReason.COMMAND);((Mob)target).setNoAi(true);target.setNoGravity(true);target.setPos(h.absoluteVec(new Vec3(1,180,4)));h.getLevel().addFreshEntity(target);target.tick();float hp=target.getMaxHealth();
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);target.setHealth(1000);target.setInvulnerableTime(0);target.damageCooldownTime=0;
            var dart=fire(h,p,KINDS.get(k),ticks,target,false);float actual=1000-target.getHealth();float expected=MAX[k]*(ticks==8?.6F:ticks==14?.8F:1);check(h,Math.abs(actual-expected)<.0002,"Unarmored adult animal takes the actual charged impact: "+type.getKey());
            var row=new JsonObject();row.addProperty("animal",type.getKey());row.addProperty("health",hp);row.addProperty("material",KINDS.get(k));row.addProperty("chargeTicks",ticks);row.addProperty("damage",actual);row.addProperty("hits",(int)Math.ceil(hp/(double)actual));animals.add(row);dart.discard();target.discard();shots++;
        }
        p.discard();root.add("armor",armor);root.add("animals",animals);root.addProperty("actualCollisions",shots);var base=java.nio.file.Path.of("").toAbsolutePath();while(!java.nio.file.Files.exists(base.resolve("AGENTS.md")))base=base.getParent();java.nio.file.Files.writeString(base.resolve("reports/revision2844-impact.json"),new GsonBuilder().setPrettyPrinting().create().toJson(root));PrimitiveSurvival.LOGGER.info("REVISION2844_IMPACT_OK actualCollisions={} armorRows={} animalRows={} persistedCharges=true",shots,armor.size(),animals.size());h.succeed();
    }
    @GameTest public void deathEndsThatLivesDebtButSurvivingReloadStillPays(GameTestHelper h){
        var p=Revision2836GameTests.player(h);long now=h.getLevel().getServer().overworld().getGameTime();p.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now+100,1000)));p.hurtServer(h.getLevel(),p.damageSources().genericKill(),10000);check(h,p.isDeadOrDying()&&DelayedDamage.pending(p)==0,"Ordinary death clears all future debt before native respawn can copy it");p.discard();
        var next=Revision2836GameTests.player(h);next.setAttached(DelayedDamage.DEBTS,List.of(new DelayedDamage.Debt(now,1000),new DelayedDamage.Debt(now+100,1000)));DelayedDamage.tick(next);check(h,next.isDeadOrDying()&&DelayedDamage.pending(next)==0,"Lethal matured debt discards later hits from that life");next.discard();
        var live=Revision2836GameTests.player(h);var debts=List.of(new DelayedDamage.Debt(now,4));var restored=DelayedDamage.Debt.CODEC.listOf().parse(net.minecraft.nbt.NbtOps.INSTANCE,DelayedDamage.Debt.CODEC.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,debts).getOrThrow()).getOrThrow();live.setAttached(DelayedDamage.DEBTS,restored);DelayedDamage.tick(live);DelayedDamage.tick(live);check(h,live.getHealth()==16&&DelayedDamage.pending(live)==0,"A surviving reload still pays exactly once");live.discard();h.succeed();
    }
    @GameTest public void standardAndSavedRegenerationDosesLastOneMinute(GameTestHelper h){
        var p=Revision2836GameTests.player(h);for(int duration:new int[]{1200,600,777}){
            p.removeAllEffects();var stack=new ItemStack(BrewingItems.RESTORATIVE);stack.set(ModComponents.HERBAL_DOSE,new HerbalDose(List.of("ginseng"),List.of(new HerbalDose.Effect("minecraft:regeneration",duration,0))));stack.finishUsingItem(h.getLevel(),p);check(h,p.getEffect(MobEffects.REGENERATION).getDuration()==(duration==777?777:1200)&&p.getEffect(MobEffects.REGENERATION).getAmplifier()==0,"New and saved standard doses use60 seconds; custom duration and strength preserved");
        }check(h,BrewingData.dose(List.of("ginseng")).effects().getFirst().ticks()==1200,"New recipe snapshot stores1200 ticks");p.discard();h.succeed();
    }
}
