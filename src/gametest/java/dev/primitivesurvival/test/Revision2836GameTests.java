package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class Revision2836GameTests {
    static final String P="primitive_survival:";
    static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    static Item item(String id){return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse(id));}
    static ServerPlayer player(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();p.setInvulnerableTime(0);return p;
    }
    static void equip(LivingEntity target,String metal,boolean head,boolean chest){
        String prefix=metal.equals("iron")?"minecraft:iron_":metal.equals("gold")?"minecraft:golden_":P+metal+"_";
        target.setItemSlot(EquipmentSlot.HEAD,head?new ItemStack(item(prefix+"helmet")):ItemStack.EMPTY);
        target.setItemSlot(EquipmentSlot.CHEST,chest?new ItemStack(item(prefix+"chestplate")):ItemStack.EMPTY);
        if(target instanceof ServerPlayer p)p.doTick();else target.tick();target.setInvulnerableTime(0);target.damageCooldownTime=0;
    }
    static LivingEntity dummy(GameTestHelper h,Vec3 at){var e=EntityTypes.IRON_GOLEM.create(h.getLevel(),EntitySpawnReason.COMMAND);e.setNoAi(true);e.setNoGravity(true);e.setPos(at);h.getLevel().addFreshEntity(e);return e;}
    @GameTest public void nativeArmorTotalsAndStrongHitThresholdsMatchApprovedPlan(GameTestHelper h){
        int[] points={4,12,14,18,19},tough={0,2,4,6,8};double[] resistance={0,.05,.05,.1,.1};float[] nine={8.712F,5.976F,5.04F,3.445714F,2.97F};int i=0;
        for(String metal:List.of("gold","brass","bronze","iron","meteoric_iron")){
            var p=player(h);equip(p,metal,true,true);check(h,p.getArmorValue()==points[i]&&Math.abs(p.getAttributeValue(Attributes.ARMOR_TOUGHNESS)-tough[i])<1e-6&&Math.abs(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)-resistance[i])<1e-6,"Actual native armor attributes "+metal);
            var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);p.setHealth(20);p.hurtServer(h.getLevel(),p.damageSources().mobAttack(wolf),9);check(h,Math.abs(20-p.getHealth()-nine[i])<.001,"Raw9 mitigation before material-specific matchup: "+metal);i++;p.discard();
        }check(h,CombatRules.damage(new ItemStack(MetalWeapons.ITEMS.get("bronze_longsword")))==7&&CombatRules.damage(new ItemStack(MetalWeapons.ITEMS.get("bronze_knife")))==5,"Only the bronze longsword gains damage");h.succeed();
    }
    @GameTest public void realDamageUsesWeightedUpperCoverageExactlyOnceForPlayersAndNpcs(GameTestHelper h){
        var attacker=player(h);var at=h.absoluteVec(new Vec3(1,180,1));
        for(boolean npc:new boolean[]{false,true})for(int coverage=0;coverage<4;coverage++)for(Item weapon:List.of(ModItems.OBSIDIAN_KNIFE,ModItems.OBSIDIAN_AXE,ModItems.STONE_KNIFE,ModItems.IRON_KNIFE)){
            LivingEntity target=npc?dummy(h,at):player(h);equip(target,"iron",(coverage&1)!=0,(coverage&2)!=0);target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);target.damageCooldownTime=0;target.setInvulnerableTime(0);
            attacker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));attacker.doTick();var source=target.damageSources().playerAttack(attacker);float raw=CombatRules.damage(attacker.getMainHandItem());float nativeDamage=net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(target,raw,source,target.getArmorValue(),(float)target.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            float covered=((coverage&1)!=0?.25F:0)+((coverage&2)!=0?.75F:0),factor=weapon==ModItems.OBSIDIAN_KNIFE?.6F:weapon==ModItems.OBSIDIAN_AXE?.8F:weapon==ModItems.STONE_KNIFE?.9F:1;
            target.hurtServer(h.getLevel(),source,raw);float actual=100-target.getHealth();check(h,Math.abs(actual-nativeDamage*(1-covered*(1-factor)))<.001,"Player/NPC post-armor material factor once; slots="+coverage+" weapon="+weapon+" actual="+actual);target.discard();
        }attacker.discard();h.succeed();
    }
    @GameTest public void successfulObsidianHitsWearTwiceIncludingLethalNpcHits(GameTestHelper h){
        var p=player(h);var at=h.absoluteVec(new Vec3(1,2,1));p.setPos(at);p.setOnGround(true);
        for(boolean npc:new boolean[]{false,true})for(boolean armor:new boolean[]{false,true})for(boolean lethal:new boolean[]{false,true}){
            LivingEntity owner=npc?Mercenary288Cases.npc(h.getLevel(),false,at.x,at.y,at.z):p;owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.OBSIDIAN_KNIFE));if(owner instanceof ServerPlayer sp)for(int i=0;i<20;i++)sp.doTick();else owner.tick();
            var target=dummy(h,at.add(0,0,1.2));equip(target,"iron",armor,armor);target.setHealth(lethal?1:100);target.damageCooldownTime=0;var used=owner.getMainHandItem();
            if(owner instanceof ServerPlayer sp){sp.setOnGround(true);sp.setSprinting(false);sp.attack(target);}else ((Mob)owner).doHurtTarget(h.getLevel(),target);
            check(h,used.getDamageValue()==(armor?2:1),"Real successful player/NPC obsidian hit wear armor="+armor+" lethal="+lethal+" npc="+npc+" wear="+used.getDamageValue());target.discard();if(npc)owner.discard();
        }
        var flake=new ItemStack(ModItems.OBSIDIAN_FLAKE,2);p.setItemInHand(InteractionHand.MAIN_HAND,flake);for(int i=0;i<20;i++)p.doTick();var armored=dummy(h,at.add(0,0,1.2));equip(armored,"iron",true,true);p.setOnGround(true);p.attack(armored);check(h,ToolWear.damage(flake)==2&&flake.getCount()==2,"The same hard-target material rule includes an obsidian flake's active-stone wear");armored.discard();p.discard();h.succeed();
    }
    @GameTest public void brokenNpcWeaponNeverRestocksAcrossEnforceAndSave(GameTestHelper h){
        var at=h.absoluteVec(new Vec3(1,2,1));for(boolean barbarian:new boolean[]{false,true}){var npc=Mercenary288Cases.npc(h.getLevel(),barbarian,at.x,at.y,at.z);if(!barbarian)equip(npc,"iron",true,true);
        var used=new ItemStack(barbarian?ModItems.STONE_AXE:ModItems.IRON_KNIFE);used.setDamageValue(used.getMaxDamage()-1);npc.setItemInHand(InteractionHand.MAIN_HAND,used);npc.tick();var target=dummy(h,at.add(0,0,1.2));
        check(h,npc.doHurtTarget(h.getLevel(),target)&&used.isEmpty()&&npc.meleeWeaponExhausted(),"Actual final native wear breaks the finite NPC weapon");
        for(int i=0;i<2;i++){dev.primitivesurvival.tribes.TribeLoadouts.enforce(npc);enforceBarbarian(npc);}check(h,npc.getMainHandItem().isEmpty(),"Armor/barbarian enforcement cannot create a replacement weapon");
        var loaded=Mercenary288Cases.reload(npc);loaded.prepareEquipment();enforceBarbarian(loaded);check(h,loaded.meleeWeaponExhausted()&&loaded.getMainHandItem().isEmpty(),"Save/reload retains exhausted weapon rather than restocking");loaded.discard();npc.discard();target.discard();}h.succeed();
    }
    static void enforceBarbarian(dev.primitivesurvival.tribes.TribeNpc npc){try{var method=npc.getClass().getDeclaredMethod("meleeOnlyArms");method.setAccessible(true);method.invoke(npc);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    @GameTest public void realSweepIsFrontFacingLimitedToTwoAndUsesThirtyPercent(GameTestHelper h){
        var p=player(h);var at=h.absoluteVec(new Vec3(1,2,1));p.setPos(at);p.setYRot(0);p.setOnGround(true);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")));for(int t=0;t<30;t++)p.doTick();p.setOnGround(true);p.setSprinting(false);p.setSpeed(.1F);p.setDeltaMovement(Vec3.ZERO);
        var main=dummy(h,at.add(0,0,1.2));var a=dummy(h,at.add(0,0,1.4));var b=dummy(h,at.add(.4,0,1.5));var extra=dummy(h,at.add(.5,0,1.6));var side=dummy(h,at.add(1.4,0,.1));var back=dummy(h,at.add(0,0,-.2));for(var t:List.of(main,a,b,extra,side,back))t.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        p.attack(main);check(h,Math.abs(100-main.getHealth()-8)<.001&&Math.abs(100-a.getHealth()-2.4)<.001&&Math.abs(100-b.getHealth()-2.4)<.001,"Primary8 and two actual secondary hits2.4");
        check(h,extra.getHealth()==100&&side.getHealth()==100&&back.getHealth()==100,"Third extra and targets outside120 degrees are untouched");check(h,Math.abs(a.getDeltaMovement().horizontalDistance()-.375)<.001,"Actual total secondary horizontal knockback is25% stronger: "+a.getDeltaMovement());for(var t:List.of(main,a,b,extra,side,back))t.discard();p.discard();h.succeed();
    }
    @GameTest public void oldNamedArmorAndSharpenedBronzeSwordMigrateIdempotently(GameTestHelper h){
        var ops=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for(String metal:List.of("brass","bronze","iron","meteoric_iron"))for(String piece:List.of("helmet","chestplate")){
            String prefix=metal.equals("iron")?"minecraft:iron_":P+metal+"_";var s=new ItemStack(item(prefix+piece));if(metal.equals("meteoric_iron"))s=MeteoricFinish.finish(s);var attrs=s.get(DataComponents.ATTRIBUTE_MODIFIERS);var base=attrs.modifiers().stream().filter(e->e.attribute().equals(Attributes.ARMOR)).findFirst().orElseThrow();
            double before=metal.equals("iron")?(piece.equals("helmet")?4:12):metal.equals("meteoric_iron")?(piece.equals("helmet")?5:13):(piece.equals("helmet")?3:7);
            var old=new ItemAttributeModifiers(attrs.modifiers().stream().filter(e->!e.attribute().equals(Attributes.KNOCKBACK_RESISTANCE)).map(e->e.attribute().equals(Attributes.ARMOR_TOUGHNESS)?new ItemAttributeModifiers.Entry(e.attribute(),new AttributeModifier(e.modifier().id(),0,e.modifier().operation()),e.slot(),e.display()):e).toList()).withModifierAdded(Attributes.ARMOR,new AttributeModifier(base.modifier().id(),before,AttributeModifier.Operation.ADD_VALUE),base.slot());
            var custom=Identifier.parse("test:independent");s.set(DataComponents.ATTRIBUTE_MODIFIERS,old.withModifierAdded(Attributes.LUCK,new AttributeModifier(custom,3,AttributeModifier.Operation.ADD_VALUE),base.slot()));s.set(DataComponents.CUSTOM_NAME,Component.literal("kept name"));s.setDamageValue(17);
            var loaded=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,s).getOrThrow()).getOrThrow();check(h,loaded.getDamageValue()==17&&loaded.getHoverName().getString().equals("kept name")&&loaded.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ARMOR,0,base.slot().test(EquipmentSlot.HEAD)?EquipmentSlot.HEAD:EquipmentSlot.CHEST)==base.modifier().amount(),"Old canonical armor migrates without wear/name loss: "+metal+piece);
            check(h,ItemStack.isSameItemSameComponents(loaded,ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,loaded).getOrThrow()).getOrThrow()),"Second load never adds toughness or resistance again");
        }
        var sword=Sharpening.finish(new ItemStack(MetalWeapons.ITEMS.get("bronze_longsword")));var attrs=sword.get(DataComponents.ATTRIBUTE_MODIFIERS);sword.set(DataComponents.ATTRIBUTE_MODIFIERS,attrs.withModifierAdded(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND));sword.setDamageValue(9);
        sword.set(ModComponents.SHARPENED_EDGE,11);
        var savedSword=ItemStack.CODEC.encodeStart(ops,sword).getOrThrow();
        savedSword.getAsJsonObject().remove("primitive_wear_v2");
        var loaded=ItemStack.CODEC.parse(ops,savedSword).getOrThrow();check(h,CombatRules.damage(loaded)==8&&loaded.getDamageValue()==18&&loaded.getMaxDamage()==400&&Sharpening.remaining(loaded)==11,"Old sharpened bronze sword becomes7+1 without refilling edge or durability");h.succeed();
    }
    @GameTest public void javelinMinimumChargeAndArmoredImpactPreservePayloadWearAndRecovery(GameTestHelper h){
        var p=player(h);var at=h.absoluteVec(new Vec3(1,2,1));p.setPos(at);p.setYRot(0);p.setXRot(0);var launcher=new ItemStack(Javelins.ITEMS.get("obsidian"));p.setItemInHand(InteractionHand.MAIN_HAND,launcher);
        check(h,!launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71993)&&Javelins.payload(launcher).getDamageValue()==0,"Seven ticks never fires or wears");
        var target=dummy(h,at.add(0,0,2));equip(target,"iron",true,true);check(h,launcher.getItem().releaseUsing(launcher,h.getLevel(),p,71992),"Eight ticks fires");var projectile=h.getLevel().getEntitiesOfClass(JavelinEntity.class,p.getBoundingBox().inflate(4)).stream().filter(e->e.getOwner()==p).findFirst().orElseThrow();
        for(int i=0;i<8&&target.getHealth()==100;i++)projectile.tick();check(h,target.getHealth()<100,"Actual reusable spear tick collides with armored target");var payload=projectile.getWeaponItem();check(h,payload.getDamageValue()==3&&payload.getOrDefault(ModComponents.JAVELIN_HALF_WEAR,0)==0,"1.5 launch plus1.5 hard-target impact wear");
        check(h,Javelins.recover(p,payload.copy())&&Javelins.payload(launcher).getDamageValue()==3&&!Javelins.recover(p,payload.copy()),"Token recovery retains exact worn spear and is not duplicable");projectile.discard();target.discard();p.discard();h.succeed();
    }
    @GameTest public void opalGlintAndShieldNativePreparationUseExistingComponents(GameTestHelper h){
        var opal=new ItemStack(Minerals.ROUGH_OPAL);check(h,opal.hasFoil()&&opal.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)&&!new ItemStack(Minerals.ROUGH_GARNET).hasFoil(),"Opal retains native glint and the excluded garnet remains without it");
        var shield=new ItemStack(ModItems.PRIMITIVE_SHIELD);check(h,shield.get(DataComponents.BLOCKS_ATTACKS).blockDelayTicks()==3&&shield.getUseAnimation()==ItemUseAnimation.BLOCK,"Native BLOCK animation with three-tick raising");var old=shield.get(DataComponents.BLOCKS_ATTACKS);shield.set(DataComponents.BLOCKS_ATTACKS,new BlocksAttacks(.25F,old.disableCooldownScale(),old.damageReductions(),old.itemDamage(),old.bypassedBy(),old.blockSound(),old.disableSound()));CombatRules.updateLegacyWeapon(shield);check(h,shield.get(DataComponents.BLOCKS_ATTACKS).blockDelayTicks()==3,"Known old saved shield updates preparation without changing its other blocking rules");h.succeed();
    }
    @GameTest public void actualNativeKineticContactAddsOneSharpenedDamageForPlayersAndHumans(GameTestHelper h) throws Exception {
        var speed=Entity.class.getDeclaredMethod("computeSpeed");speed.setAccessible(true);var at=h.absoluteVec(new Vec3(1,220,1));
        for(boolean npc:new boolean[]{false,true})for(boolean sharp:new boolean[]{false,true}){
            LivingEntity owner=npc?Mercenary288Cases.npc(h.getLevel(),false,at.x,at.y,at.z):player(h);if(owner instanceof Mob mob)mob.setNoAi(true);
            var spear=new ItemStack(Items.IRON_SPEAR);if(sharp)spear=Sharpening.finish(spear);owner.setItemInHand(InteractionHand.MAIN_HAND,spear);if(owner instanceof ServerPlayer p)p.doTick();else owner.tick();
            owner.setPos(at);speed.invoke(owner);owner.setPos(at.add(0,0,.6));speed.invoke(owner);if(owner instanceof ServerPlayer p)p.setKnownMovement(new Vec3(0,0,.6));owner.setYRot(0);owner.setXRot(0);owner.startUsingItem(InteractionHand.MAIN_HAND);var target=dummy(h,at.add(0,0,2));
            var kinetic=spear.get(DataComponents.KINETIC_WEAPON);float motion=(float)KineticWeapon.getMotion(owner).z;float expected=(float)owner.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)+(int)Math.floor(motion*kinetic.damageMultiplier())+(sharp?1:0);
            kinetic.damageEntities(spear,spear.getUseDuration(owner)-kinetic.delayTicks()-1,owner,EquipmentSlot.MAINHAND);
            check(h,Math.abs(100-target.getHealth()-expected)<.001&&expected>=12,"Native kinetic collision adds sharpened+1 once; npc="+npc+" sharp="+sharp+" velocity="+motion+" damage="+(100-target.getHealth())+" expected="+expected);
            check(h,spear.getDamageValue()==1&&(!sharp||Sharpening.remaining(spear)==24),"Successful player/NPC kinetic contact uses native wear and spends one edge unit");owner.discard();target.discard();
        }
        check(h,new ItemStack(ModItems.FIRE_HARDENED_SPEAR).get(DataComponents.KINETIC_WEAPON).damageMultiplier()==.75F&&new ItemStack(MetalWeapons.ITEMS.get("bronze_spear")).get(DataComponents.KINETIC_WEAPON).damageMultiplier()==.9F,"Only approved fire-hardened/bronze kinetic coefficients change");h.succeed();
    }
}
