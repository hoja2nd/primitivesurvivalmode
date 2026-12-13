package dev.primitivesurvival.test;

import com.google.gson.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.tribes.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;

/** Measurement fixture only. Never changes production equipment or user worlds. */
public final class CombatBalanceAuditGameTests {
    private static final String P="primitive_survival:";
    private static final List<String> SETS=List.of("none","gold","brass","bronze","iron","meteoric_iron");
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    private static Item item(String id){return BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id));}
    private static ServerPlayer player(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);
        new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        p.doTick();p.setInvulnerableTime(0);return p;
    }
    private static void equip(ServerPlayer p,String metal){
        p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY);
        if(!metal.equals("none")){
            String prefix=metal.equals("gold")?"minecraft:golden_":metal.equals("iron")?"minecraft:iron_":P+metal+"_";
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item(prefix+"helmet")));
            p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(item(prefix+"chestplate")));
        }
        p.doTick();p.setInvulnerableTime(0);p.damageCooldownTime=0;
    }
    private static double attribute(ItemStack s,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> key,double base){
        return s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).compute(key,base,EquipmentSlot.MAINHAND);
    }
    private static JsonObject row(ItemStack s){
        var r=new JsonObject();r.addProperty("id",BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
        double damage=CombatRules.damage(s),speed=attribute(s,Attributes.ATTACK_SPEED,4);
        r.addProperty("damage",damage);r.addProperty("speed",speed);r.addProperty("full_recharge_ticks",(int)Math.ceil((float)(20/speed)));
        r.addProperty("nominal_dps",damage*speed);r.addProperty("durability",s.getMaxDamage());
        if(s.getItem() instanceof StoneItem stone)r.addProperty("custom_stone_durability",stone.stoneDurability);
        r.addProperty("wear_per_melee",s.getOrDefault(DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(0)).itemDamagePerAttack());
        r.addProperty("reach",s.has(DataComponents.ATTACK_RANGE)?s.get(DataComponents.ATTACK_RANGE).toString():"native player default");
        r.addProperty("kinetic",s.has(DataComponents.KINETIC_WEAPON));
        r.addProperty("sweep",s.is(net.minecraft.tags.ItemTags.SWORDS));
        if(s.has(DataComponents.KINETIC_WEAPON))r.addProperty("kinetic_component",s.get(DataComponents.KINETIC_WEAPON).toString());
        if(Sharpening.eligible(s)){r.addProperty("sharpened_damage",CombatRules.damage(Sharpening.finish(s)));r.addProperty("edge_wear_capacity",Sharpening.capacity(s));}
        return r;
    }
    @GameTest(maxTicks=100) public void measureRegisteredEquipmentNativeMitigationNpcDamageAndCrowdSchedules(GameTestHelper h) throws Exception {
        var root=new JsonObject();String version=net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(PrimitiveSurvival.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();root.addProperty("version",version);
        root.addProperty("method","Registered native components, real ServerPlayer.hurtServer, real NPC doHurtTarget; synthetic contact schedules with native damage cooldown. No regeneration, blocking, movement or counterattacks in schedules.");
        var catalog=new JsonArray();var nativeExtras=new JsonArray();var candidates=new ArrayList<ItemStack>();
        Set<Item> visible=Collections.newSetFromMap(new IdentityHashMap<>());CreativeCatalog.entries().forEach(s->visible.add(s.getItem()));
        for(var i:BuiltInRegistries.ITEM){
            var id=BuiltInRegistries.ITEM.getKey(i);var s=new ItemStack(i);
            boolean melee=s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers().stream().anyMatch(e->e.attribute().equals(Attributes.ATTACK_DAMAGE));
            if(!melee)continue;
            if(id.getNamespace().equals("primitive_survival")||visible.contains(i)){catalog.add(row(s));candidates.add(s);}else if(id.getNamespace().equals("minecraft"))nativeExtras.add(row(s));
        }
        root.add("weapons",catalog);root.add("other_native_weapons",nativeExtras);
        var throwsJson=new JsonArray();
        for(var entry:Javelins.ITEMS.entrySet()){
            var r=new JsonObject();r.addProperty("material",entry.getKey());r.addProperty("impact",JavelinItem.impactDamage(new ItemStack(entry.getValue())));
            var payload=new ItemStack(entry.getValue().spear());if(Sharpening.eligible(payload))r.addProperty("sharpened_impact",4*CombatRules.damage(Sharpening.finish(payload)));
            r.addProperty("wear_per_throw",payload.getOrDefault(DataComponents.WEAPON,new net.minecraft.world.item.component.Weapon(1)).itemDamagePerAttack()*1.5);
            throwsJson.add(r);
        }root.add("javelins",throwsJson);
        var sourcePlayer=player(h);var armor=new JsonArray();var matrix=new JsonArray();int checks=0;
        var incoming=new TreeSet<Float>(List.of(1f,2f,4f,5f,6f,7f,8f,9f,10f,12f,14f,16f,18f,20f,24f,28f,32f));
        candidates.forEach(s->{incoming.add(CombatRules.damage(s));if(Sharpening.eligible(s))incoming.add(CombatRules.damage(Sharpening.finish(s)));});
        for(String metal:SETS){
            var victim=player(h);equip(victim,metal);
            var r=new JsonObject();r.addProperty("set",metal);r.addProperty("armor",victim.getArmorValue());r.addProperty("toughness",victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS));r.addProperty("knockback_resistance",victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            r.addProperty("helmet_durability",victim.getItemBySlot(EquipmentSlot.HEAD).getMaxDamage());r.addProperty("chest_durability",victim.getItemBySlot(EquipmentSlot.CHEST).getMaxDamage());armor.add(r);
            for(float damage:incoming){
                victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);victim.setHealth(100);victim.damageCooldownTime=0;victim.setInvulnerableTime(0);
                var source=victim.damageSources().playerAttack(sourcePlayer);
                float expected=net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(victim,damage,source,victim.getArmorValue(),(float)victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
                victim.hurtServer(h.getLevel(),source,damage);float actual=100-victim.getHealth();
                check(h,Math.abs(expected-actual)<0.0001,"Native mitigation "+metal+" raw="+damage+" actual="+actual);checks++;
                var cell=new JsonObject();cell.addProperty("armor",metal);cell.addProperty("raw",damage);cell.addProperty("health_damage",actual);cell.addProperty("hits_to_kill_20hp",(int)Math.ceil(20/actual));matrix.add(cell);
            }
            victim.discard();
        }root.add("armor",armor);root.add("matrix",matrix);root.addProperty("mitigation_checks",checks);
        var npcs=new JsonArray();
        var npcAt=h.absolutePos(new net.minecraft.core.BlockPos(2,200,2));
        for(boolean barbarian:new boolean[]{false,true})for(String weapon:List.of(P+"stone_knife",P+"stone_axe",P+"stone_spear",P+"obsidian_knife","minecraft:iron_axe",P+"iron_longsword")){
            var n=Mercenary288Cases.npc(h.getLevel(),barbarian,npcAt.getX(),npcAt.getY(),npcAt.getZ());n.setNoAi(true);n.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item(weapon)));n.tick();
            var p=player(h);p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);p.setHealth(100);p.damageCooldownTime=0;p.setInvulnerableTime(0);
            check(h,n.doHurtTarget(h.getLevel(),p),"Actual NPC strike "+weapon);var r=new JsonObject();r.addProperty("barbarian",barbarian);r.addProperty("weapon",weapon);r.addProperty("attack_attribute",n.getAttributeValue(Attributes.ATTACK_DAMAGE));r.addProperty("actual_unarmored",100-p.getHealth());r.addProperty("base_attack",n.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));r.addProperty("interval",AttackSpeed2810GameTests.goal(n).attackIntervalTicks());npcs.add(r);n.discard();p.discard();
        }root.add("npc_strikes",npcs);
        var ranged=new JsonArray();sourcePlayer.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2,180,2)));sourcePlayer.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        for(var bow:List.of(Archery.LONGBOW,Archery.HORN_BOW))for(int charge:new int[]{10,20}){
            sourcePlayer.getInventory().clearContent();sourcePlayer.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bow));sourcePlayer.getInventory().setItem(1,new ItemStack(Archery.ARROW,2));
            ((BowItem)bow).releaseUsing(sourcePlayer.getMainHandItem(),h.getLevel(),sourcePlayer,72000-charge);
            var arrows=h.getLevel().getEntitiesOfClass(Archery.StoneArrow.class,sourcePlayer.getBoundingBox().inflate(5));
            check(h,arrows.size()==1,"Actual native bow release produces one arrow");var arrow=arrows.getFirst();
            var r=new JsonObject();r.addProperty("bow",BuiltInRegistries.ITEM.getKey(bow).toString());r.addProperty("charge_ticks",charge);r.addProperty("speed_at_release",arrow.getDeltaMovement().length());double base=((dev.primitivesurvival.mixin.ArrowDamageAccess)(Object)arrow).primitive$damage();r.addProperty("projectile_base",base);r.addProperty("critical",arrow.isCritArrow());r.addProperty("ideal_speed_raw",(int)Math.ceil(BowItem.getPowerForTime(charge)*4*base));ranged.add(r);arrow.discard();
        }root.add("bow_releases",ranged);
        var sweeps=new JsonArray();
        for(String weapon:List.of(P+"bronze_longsword",P+"iron_longsword",P+"meteoric_iron_longsword",P+"iron_knife")){
            var primary=h.spawn(net.minecraft.world.entity.EntityTypes.IRON_GOLEM,new net.minecraft.core.BlockPos(1,2,1));var secondary=h.spawn(net.minecraft.world.entity.EntityTypes.IRON_GOLEM,new net.minecraft.core.BlockPos(2,2,1));primary.setNoAi(true);secondary.setNoAi(true);
            var attacker=player(h);attacker.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(1,2,0)));attacker.setOnGround(true);attacker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item(weapon)));for(int i=0;i<30;i++)attacker.doTick();attacker.setOnGround(true);attacker.setSprinting(false);attacker.setSpeed(.1F);attacker.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            float before=primary.getHealth(),next=secondary.getHealth();attacker.attack(primary);
            var r=new JsonObject();r.addProperty("weapon",weapon);r.addProperty("primary_damage",before-primary.getHealth());r.addProperty("secondary_damage",next-secondary.getHealth());sweeps.add(r);
            PrimitiveSurvival.LOGGER.info("COMBAT_BALANCE_SWEEP {}",r);
            check(h,before>primary.getHealth(),"Actual charged melee damages primary");check(h,weapon.endsWith("longsword")?Math.abs(next-secondary.getHealth()-CombatBalance.sweepDamage(attacker.getMainHandItem()))<.001:next==secondary.getHealth(),"Unenchanted longsword sweeps for one; dagger does not: "+r+" charge="+attacker.getAttackStrengthScale(0)+" known="+attacker.getKnownMovement());primary.discard();secondary.discard();attacker.discard();
        }root.add("actual_sweeps",sweeps);
        var throughput=new JsonArray();
        for(var weapon:candidates){
            int interval=(int)Math.ceil((float)(20/attribute(weapon,Attributes.ATTACK_SPEED,4)));int period=interval*(int)Math.ceil(10.0/interval);
            for(String metal:List.of("none","iron")){
                var victim=player(h);equip(victim,metal);victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);victim.setHealth(1000);sourcePlayer.setItemInHand(InteractionHand.MAIN_HAND,weapon.copy());int hits=0;
                for(int t=0;t<200;t++){
                    if(victim.damageCooldownTime>0)victim.damageCooldownTime--;
                    if(t%interval==0){float before=victim.getHealth();victim.hurtServer(h.getLevel(),victim.damageSources().playerAttack(sourcePlayer),CombatRules.damage(weapon));if(victim.getHealth()<before)hits++;}
                }
                check(h,hits==(int)Math.ceil(200.0/period),"Native same-target cooldown for "+weapon+" interval="+interval);
                var r=new JsonObject();r.addProperty("weapon",BuiltInRegistries.ITEM.getKey(weapon.getItem()).toString());r.addProperty("armor",metal);r.addProperty("hits_in_200_ticks",hits);r.addProperty("health_damage_in_200_ticks",1000-victim.getHealth());r.addProperty("steady_hit_period",period);r.addProperty("unarmored_steady_dps",CombatRules.damage(weapon)*20/period);throughput.add(r);victim.discard();
            }
        }root.add("fully_recharged_same_target",throughput);
        var crowd=new JsonArray();
        for(String metal:SETS)for(String weapon:List.of(P+"stone_axe",P+"stone_knife",P+"stone_spear"))for(int count:new int[]{1,3,5})for(boolean staggered:new boolean[]{false,true}){
            var victim=player(h);equip(victim,metal);victim.setHealth(20);
            var attackers=new ArrayList<TribeNpc>();
            for(int k=0;k<count;k++){var n=Mercenary288Cases.npc(h.getLevel(),true,npcAt.getX()+k,npcAt.getY(),npcAt.getZ());n.setNoAi(true);n.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item(weapon)));n.tick();attackers.add(n);}
            int interval=AttackSpeed2810GameTests.goal(attackers.getFirst()).attackIntervalTicks();int landed=0,attempts=0,death=-1;
            for(int t=0;t<=1200&&victim.isAlive();t++){
                if(victim.damageCooldownTime>0)victim.damageCooldownTime--;
                for(int k=0;k<count&&victim.isAlive();k++){
                    int phase=staggered?k*interval/count:0;if(t<phase||(t-phase)%interval!=0)continue;
                    float before=victim.getHealth();var n=attackers.get(k);attempts++;
                    victim.hurtServer(h.getLevel(),victim.damageSources().mobAttack(n),(float)n.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    if(victim.getHealth()<before)landed++;if(!victim.isAlive())death=t;
                }
            }
            check(h,death>=0,"Bounded native contact schedule reaches lethal damage");var r=new JsonObject();r.addProperty("armor",metal);r.addProperty("weapon",weapon);r.addProperty("attackers",count);r.addProperty("staggered",staggered);r.addProperty("interval",interval);r.addProperty("death_tick",death);r.addProperty("landed",landed);r.addProperty("attempts",attempts);crowd.add(r);attackers.forEach(Entity::discard);victim.discard();
        }root.add("contact_schedules",crowd);
        sourcePlayer.discard();
        Path base=Path.of("").toAbsolutePath();while(!Files.exists(base.resolve("AGENTS.md"))&&base.getParent()!=null)base=base.getParent();
        check(h,Files.exists(base.resolve("AGENTS.md")),"Report lives inside canonical checkout");
        Path output=base.resolve("reports/combat-balance-"+version+".json");Files.createDirectories(output.getParent());Files.writeString(output,new GsonBuilder().setPrettyPrinting().create().toJson(root));
        PrimitiveSurvival.LOGGER.info("COMBAT_BALANCE_AUDIT weapons={} armor={} mitigation={} schedules={} report={}",catalog.size(),armor.size(),checks,crowd.size(),output);h.succeed();
    }
}
