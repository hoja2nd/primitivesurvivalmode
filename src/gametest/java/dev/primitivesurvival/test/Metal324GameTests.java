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

import dev.primitivesurvival.dimensions.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.*;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.component.KineticWeapon;

public final class Metal324GameTests {
    private static final String MOD="primitive_survival:";
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static ItemStack stack(String id){return new ItemStack(RecipeCatalog.item(id));}
    private static final List<String> SETS=List.of("none","gold","brass","bronze","iron","meteoric_iron","netherite");
    private static final List<EquipmentSlot> SLOTS=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS);

    private static void dress(LivingEntity target,String material){
        String prefix=switch(material){
            case "gold" -> "minecraft:golden_";
            case "iron","netherite" -> "minecraft:"+material+"_";
            default -> MOD+material+"_";
        };
        if(!material.equals("none")){
            target.setItemSlot(EquipmentSlot.HEAD,stack(prefix+"helmet"));
            target.setItemSlot(EquipmentSlot.CHEST,stack(prefix+"chestplate"));
            target.setItemSlot(EquipmentSlot.LEGS,stack(material.equals("netherite")?"minecraft:netherite_leggings":MOD+material+"_greaves"));
        }
        if(target instanceof ServerPlayer player)player.doTick();else target.tick();
        target.setInvulnerableTime(0);
        target.damageCooldownTime=0;
        target.setDeltaMovement(Vec3.ZERO);
    }
    private static double stat(LivingEntity target,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> key){
        return target.getAttributeValue(key);
    }
    private static void output(String name,List<String> rows)throws Exception{
        Path base=Path.of("").toAbsolutePath();
        while(!Files.exists(base.resolve("build.gradle"))&&base.getParent()!=null)base=base.getParent();
        Path file=base.resolve("reports/metal-0.31.24/"+name+".csv");
        Files.createDirectories(file.getParent());Files.write(file,rows);
    }
    private static void add(List<String> rows,String weapon,boolean sharp,String mode,String armor,double damage,int wear){
        rows.add(weapon+","+sharp+","+mode+","+armor+","+damage+","+wear);
    }
    static void verifyEquipment(){
        for(String row:List.of("iron_knife 250","iron_longsword 500","iron_spear 250","iron_axe 750","iron_shovel 500",
                "iron_pickaxe 1250","iron_hammer 2500","bronze_knife 200","bronze_longsword 400","bronze_spear 200",
                "bronze_axe 600","bronze_shovel 400","gold_longsword 64","gold_spear 32","gold_axe 96",
                "meteoric_iron_knife 375","meteoric_iron_longsword 750","netherite_knife 750 7 2.5",
                "netherite_longsword 1500 10 1.4","netherite_sword 1500 10 1.4","netherite_spear 750 8 0.87",
                "netherite_axe 2250 10 0.8","netherite_shovel 1500 6.5 0.9","netherite_pickaxe 3750 6 1.05",
                "netherite_hammer 7500 8 1.2")){
            var parts=row.split(" ");
            var id=parts[0];
            var tool=stack((id.matches("(iron|netherite)_(sword|spear|axe|pickaxe|shovel)")?"minecraft:":MOD)+id);
            check(tool.getMaxDamage()==Integer.parseInt(parts[1]),"Durability "+row);
            if(parts.length==4){
                var attrs=tool.get(DataComponents.ATTRIBUTE_MODIFIERS);
                check(Math.abs(attrs.compute(Attributes.ATTACK_DAMAGE,1,EquipmentSlot.MAINHAND)-Double.parseDouble(parts[2]))<.001
                    &&Math.abs(attrs.compute(Attributes.ATTACK_SPEED,4,EquipmentSlot.MAINHAND)-Double.parseDouble(parts[3]))<.001
                    &&!Sharpening.eligible(tool),"Attack, speed or sharpening "+row);
            }
        }
        for(var slot:SLOTS){
            var item=new ItemStack(switch(slot){case HEAD->Items.NETHERITE_HELMET;case CHEST->Items.NETHERITE_CHESTPLATE;default->Items.NETHERITE_LEGGINGS;});
            var attrs=item.get(DataComponents.ATTRIBUTE_MODIFIERS);
            check(item.getMaxDamage()==(slot==EquipmentSlot.HEAD?495:slot==EquipmentSlot.CHEST?720:675)
                &&attrs.compute(Attributes.ARMOR,0,slot)==(slot==EquipmentSlot.HEAD?5:slot==EquipmentSlot.CHEST?15:4)
                &&attrs.compute(Attributes.ARMOR_TOUGHNESS,0,slot)==4
                &&Math.abs(attrs.compute(Attributes.KNOCKBACK_RESISTANCE,0,slot)-.1)<.00001,"Armor "+slot);
        }
    }

    // Isolate each live recipe role and cost from grid layout and other tools.
    private static String craftWear(String id,ItemStack tool){
        var roles=ToolFunctions.of(tool);
        var costs=new TreeSet<Integer>();
        var material=new CraftingEngine.Stack("material",1,0,0,1,Set.of(),false,false);
        var input=new CraftingEngine.Stack(id,1,0,ToolWear.maximum(tool),1,roles,ToolFunctions.fragile(tool),false);
        for(var data:RecipeCatalog.all().values())for(var option:data.getAsJsonArray("tools")){
            for(var entry:option.getAsJsonObject().entrySet()){
                int cost=entry.getValue().getAsInt();
                if(!roles.contains(entry.getKey())||!costs.add(cost))continue;
                var recipe=new CraftingEngine.Recipe("wear","test",List.of(new CraftingEngine.Ingredient(Set.of("material"),1)),
                    List.of(Map.of(entry.getKey(),cost)),"hand",material);
                var result=new CraftingEngine().craft(List.of(input,material),recipe,1,Map.of(),Set.of("hand"));
                check(result.crafted()==1&&result.inventory().get(0).damage()==cost,"Craft wear "+id+" "+entry);
            }
        }
        return String.join("/",costs.stream().map(Object::toString).toList());
    }

    @GameTest(maxTicks=200)
    public void fullCombatMatrix(GameTestHelper h)throws Exception{
        verifyEquipment();
        var p=Revision2836GameTests.player(h);
        var w=h.getLevel();
        var at=h.absoluteVec(new Vec3(1,221,1));
        var rows=new ArrayList<String>();rows.add("weapon,sharp,mode,armor,damage,wear");
        var armorRows=new ArrayList<String>();armorRows.add("set,slot,defense,toughness,knockback,durability");
        var stats=new ArrayList<String>();stats.add("weapon,damage,speed,durability,recharge,interval,mining,edge,craft");
        var kineticSpeed=Entity.class.getDeclaredMethod("computeSpeed");kineticSpeed.setAccessible(true);
        var impact=JavelinEntity.class.getDeclaredMethod("onHitEntity",EntityHitResult.class);impact.setAccessible(true);
        for(String material:SETS){
            var dummy=Revision2836GameTests.player(h);
            dress(dummy,material);
            for(var slot:SLOTS){
                var piece=dummy.getItemBySlot(slot);
                var attrs=piece.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
                armorRows.add(material+","+slot+","+attrs.compute(Attributes.ARMOR,0,slot)+","+attrs.compute(Attributes.ARMOR_TOUGHNESS,0,slot)+","+attrs.compute(Attributes.KNOCKBACK_RESISTANCE,0,slot)+","+piece.getMaxDamage());
            }
            armorRows.add(material+",set,"+dummy.getArmorValue()+","+stat(dummy,Attributes.ARMOR_TOUGHNESS)+","+stat(dummy,Attributes.KNOCKBACK_RESISTANCE)+",0");
            if(material.equals("netherite")){
                check(dummy.getArmorValue()==24&&stat(dummy,Attributes.ARMOR_TOUGHNESS)==12&&Math.abs(stat(dummy,Attributes.KNOCKBACK_RESISTANCE)-.3)<.00001,"Full Netherite stats "+armorRows);
                check(CombatBalance.coverage(dummy)==1,"Both hard armor pieces");
            }
            dummy.discard();
        }
        output("armor",armorRows);
        Set<Item> visible=new HashSet<>();
        CreativeCatalog.entries().forEach(s->visible.add(s.getItem()));
        for(var item:BuiltInRegistries.ITEM){
            String id=BuiltInRegistries.ITEM.getKey(item).toString();
            if(!visible.contains(item)&&!id.startsWith(MOD)&&item!=Items.NETHERITE_SWORD)continue;
            var raw=new ItemStack(item);
            if(raw.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY).modifiers().stream().noneMatch(e->e.attribute().equals(Attributes.ATTACK_DAMAGE)))continue;
            p.setItemInHand(InteractionHand.MAIN_HAND,raw);p.doTick();
            var mine=raw.copy();
            p.setItemInHand(InteractionHand.MAIN_HAND,mine);
            mine.mineBlock(w,Blocks.STONE.defaultBlockState(),h.absolutePos(BlockPos.ZERO),p);
            p.setItemInHand(InteractionHand.MAIN_HAND,raw);p.doTick();
            p.resetAttackStrengthTicker();
            int ticks=0;
            while(p.getAttackStrengthScale(0)<1 && ticks<80){p.doTick();ticks++;}
            check(ticks<80,"Recharge "+id);
            double damage=stat(p,Attributes.ATTACK_DAMAGE),speed=stat(p,Attributes.ATTACK_SPEED);
            check(Math.abs(damage-CombatRules.damage(raw))<.001,"Equipped damage "+id+" "+damage);
            var timer=Revision2836GameTests.dummy(h,at.add(0,0,2));
            timer.hurtServer(w,timer.damageSources().playerAttack(p),1);
            int delay=0;
            do{timer.tick();delay++;}while(delay<25&&!timer.hurtServer(w,timer.damageSources().playerAttack(p),1));
            timer.discard();
            stats.add(id+","+damage+","+speed+","+ToolWear.maximum(raw)+","+ticks+","+Math.max(delay,ticks)+","+ToolWear.damage(mine)+","+(Sharpening.eligible(raw)?Sharpening.capacity(raw):0)+","+(id.matches(".*:(iron|netherite|bronze|gold|meteoric_iron)_.*")?craftWear(id,raw):""));
            for(boolean sharp:new boolean[]{false,true}){
                if(sharp&&!Sharpening.eligible(raw))continue;
                var source=sharp?Sharpening.finish(raw):raw;
                for(String material:SETS){
                    p.stopUsingItem();
                    var held=source.copy();
                    p.setItemInHand(InteractionHand.MAIN_HAND,held);
                    p.doTick();for(int i=0;i<=ticks;i++)p.doTick();
                    p.setPos(at);p.setSprinting(false);p.setOnGround(true);p.setSpeed(.1F);p.setDeltaMovement(Vec3.ZERO);p.setKnownMovement(Vec3.ZERO);p.setYRot(0);p.setXRot(0);p.fallDistance=0;
                    var target=Revision2836GameTests.dummy(h,at.add(0,0,2));dress(target,material);
                    var second=held.is(CombatBalance.LONGSWORDS)?Revision2836GameTests.dummy(h,at.add(.85,0,2)):null;
                    if(second!=null)dress(second,material);
                    p.attack(target);
                    add(rows,id,sharp,"melee",material,100-target.getHealth(),ToolWear.damage(held));
                    if(second!=null){
                        add(rows,id,sharp,"sweep",material,100-second.getHealth(),0);
                        second.discard();
                    }
                    target.discard();
                    var kinetic=source.get(DataComponents.KINETIC_WEAPON);
                    if(kinetic==null)continue;
                    var spear=source.copy();p.setItemInHand(InteractionHand.MAIN_HAND,spear);p.doTick();
                    p.setPos(at);kineticSpeed.invoke(p);p.setPos(at.add(0,0,.6));kineticSpeed.invoke(p);
                    p.setKnownMovement(new Vec3(0,0,.6));p.setYRot(0);p.setXRot(0);
                    p.startUsingItem(InteractionHand.MAIN_HAND);
                    var charge=Revision2836GameTests.dummy(h,at.add(0,0,2));dress(charge,material);
                    kinetic.damageEntities(spear,spear.getUseDuration(p)-kinetic.delayTicks()-1,p,EquipmentSlot.MAINHAND);
                    add(rows,id,sharp,"charge",material,100-charge.getHealth(),ToolWear.damage(spear));
                    charge.discard();p.stopUsingItem();
                    if(Javelins.ITEMS.values().stream().noneMatch(j->j.spear()==item))continue;
                    var shot=new JavelinEntity(w,p,source.copy());
                    var victim=Revision2836GameTests.dummy(h,at.add(0,0,2));dress(victim,material);
                    shot.setDeltaMovement(new Vec3(0,0,3));
                    impact.invoke(shot,new EntityHitResult(victim));
                    add(rows,id,sharp,"throw",material,100-victim.getHealth(),ToolWear.damage(shot.getWeaponItem()));
                    victim.discard();shot.discard();
                }
            }
        }
        output("damage",rows);output("tools",stats);
        p.discard();h.succeed();
    }

    @GameTest public void legacyStacksAndLoadedSpears(GameTestHelper h){
        var ops=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for(String row:List.of("iron_axe 250 750","iron_shovel 250 500","netherite_axe 2031 2250","netherite_spear 2031 750",
                "netherite_shovel 2031 1500","netherite_pickaxe 2031 3750","netherite_helmet 407 495","netherite_chestplate 592 720",
                "netherite_leggings 555 675","primitive_survival:netherite_knife 2031 750","primitive_survival:netherite_longsword 2031 1500",
                "primitive_survival:netherite_hammer 2031 7500","primitive_survival:iron_longsword 250 500","primitive_survival:bronze_longsword 200 400",
                "primitive_survival:bronze_axe 200 600","primitive_survival:bronze_shovel 200 400","primitive_survival:gold_axe 32 96",
                "primitive_survival:gold_longsword 32 64","primitive_survival:meteoric_iron_longsword 375 750")){
            var parts=row.split(" ");
            String id=parts[0].contains(":")?parts[0]:"minecraft:"+parts[0];
            int old=Integer.parseInt(parts[1]),maximum=Integer.parseInt(parts[2]);
            var item=stack(id);
            item.set(DataComponents.CUSTOM_NAME,Component.literal("kept"));
            if(Sharpening.eligible(item)){
                item=Sharpening.finish(item);item.set(ModComponents.SHARPENED_EDGE,2);
            }
            if(id.contains("meteoric"))item=MeteoricFinish.finish(item);
            var ench=h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING);
            item.enchant(ench,1);
            for(int wear:new int[]{1,old/2,old-1}){
                item.set(DataComponents.DAMAGE,wear);
                var data=ItemStack.CODEC.encodeStart(ops,item).getOrThrow().getAsJsonObject();
                data.remove("primitive_wear_v2");
                var next=ItemStack.CODEC.parse(ops,data).getOrThrow();
                int expected=Math.clamp(Math.round((double)wear*maximum/old),1,maximum-1);
                check(next.getMaxDamage()==maximum&&next.getDamageValue()==expected,"Wear "+id+" "+wear+" -> "+next.getDamageValue()+" expected "+expected);
                check(next.getHoverName().getString().equals("kept") && next.isEnchanted() && Sharpening.remaining(next)==Sharpening.remaining(item)
                    && MeteoricFinish.etched(next)==MeteoricFinish.etched(item),"Metadata "+id);
                var again=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,next).getOrThrow()).getOrThrow();
                check(ItemStack.matches(next,again)&&ItemStack.matches(next,next.copy()),"Idempotent "+id);
            }
            item.set(DataComponents.MAX_DAMAGE,8765);item.set(DataComponents.DAMAGE,300);
            item.set(DataComponents.ATTRIBUTE_MODIFIERS,CombatRules.attributes(37,2.3F));
            var custom=ItemStack.CODEC.encodeStart(ops,item).getOrThrow().getAsJsonObject();
            custom.remove("primitive_wear_v2");
            check(ItemStack.matches(item,ItemStack.CODEC.parse(ops,custom).getOrThrow()),"Preserve custom attributes "+id);
        }
        var launcher=new ItemStack(Javelins.ITEMS.get("netherite"));
        var spear=new ItemStack(Items.NETHERITE_SPEAR);
        spear.set(DataComponents.DAMAGE,1600);
        spear.set(ModComponents.JAVELIN_HALF_WEAR,1);
        Javelins.load(launcher,spear);
        var saved=ItemStack.CODEC.encodeStart(ops,launcher).getOrThrow().getAsJsonObject();
        var payload=saved.getAsJsonObject("components").getAsJsonArray("minecraft:charged_projectiles").get(0).getAsJsonObject();
        payload.remove("primitive_wear_v2");
        var loaded=ItemStack.CODEC.parse(ops,saved).getOrThrow();
        var recovered=Javelins.payload(loaded);
        check(recovered.getDamageValue()==591 && recovered.getMaxDamage()==750 && recovered.get(ModComponents.JAVELIN_HALF_WEAR)==1
            && JavelinItem.impactDamage(loaded)==32,"Loaded spear raw wear retained before clamp: "+recovered.getDamageValue());
        var player=Revision2836GameTests.player(h);
        loaded.remove(DataComponents.CHARGED_PROJECTILES);
        loaded.set(ModComponents.JAVELIN_TOKEN,"test324");recovered.set(ModComponents.JAVELIN_TOKEN,"test324");
        player.setItemInHand(InteractionHand.MAIN_HAND,loaded);
        check(Javelins.recover(player,recovered)&&Javelins.payload(loaded).getDamageValue()==591,"Recovery retained wear");
        player.discard();
        h.succeed();
    }

    @GameTest public void spawnRollsAndReload(GameTestHelper h)throws Exception{
        var random=new Random(3242026L);
        var rates=new ArrayList<String>();
        rates.add("population,samples,sword,chest,legs,gold_legs,multiple");
        for(String type:List.of("piglin","brute")){
            int swords=0,chests=0,legs=0,gold=0,multiple=0;
            UUID swordId=null,chestId=null,legsId=null,goldId=null;
            for(int i=0;i<100000;i++){
                var id=new UUID(random.nextLong(),random.nextLong());
                var roll=PiglinEquipment.roll(id);
                if(roll.sword()){swords++;swordId=id;}
                if(roll.chest()){chests++;chestId=id;}
                if(roll.legs()){legs++;legsId=id;}
                else if(roll.gold()){gold++;goldId=id;}
                if((roll.sword()?1:0)+(roll.legs()?1:0)+(roll.chest()?1:0)>1)multiple++;
            }
            rates.add(type+",100000,"+swords+","+chests+","+legs+","+gold+","+multiple);
            for(int count:new int[]{swords,chests,legs})check(count>370&&count<630,"Rare count "+count);
            check(multiple>0 && gold>9000 && gold<11000,"Independent slots and gold fallback");
            var w=h.getLevel();
            for(UUID id:List.of(swordId,chestId,legsId,goldId)){
                var pig=(type.equals("piglin")?EntityTypes.PIGLIN:EntityTypes.PIGLIN_BRUTE).create(w,EntitySpawnReason.STRUCTURE);
                pig.setUUID(id);pig.setBaby(false);
                pig.finalizeSpawn(w,w.getCurrentDifficultyAt(h.absolutePos(BlockPos.ZERO)),EntitySpawnReason.STRUCTURE,null);
                var slot=id==swordId?EquipmentSlot.MAINHAND:id==chestId?EquipmentSlot.CHEST:EquipmentSlot.LEGS;
                Item expected=id==swordId?MetalWeapons.ITEMS.get("netherite_longsword"):id==chestId?Items.NETHERITE_CHESTPLATE:
                    id==legsId?Items.NETHERITE_LEGGINGS:RecipeCatalog.item(MOD+"gold_greaves");
                check(pig.getItemBySlot(slot).is(expected),"Spawn "+type+" "+expected);
                var copy=Mercenary288Cases.reload(pig);
                check(copy.getItemBySlot(slot).is(expected),"Reload retained "+type+" "+expected);
                copy.setItemSlot(slot,ItemStack.EMPTY);PiglinEquipment.finishSpawn(copy);
                check(copy.getItemBySlot(slot).isEmpty(),"No refill "+type);
                pig.discard();copy.discard();
            }
        }
        for(String culture:List.of("tribesman","pale_tribesman","neanderthal")){
            var npc=Tribes.TYPES.get(culture).create(h.getLevel(),EntitySpawnReason.COMMAND);
            npc.configure(UUID.randomUUID(),"woodland",h.absolutePos(BlockPos.ZERO),false);
            for(int i=0;i<10000;i++){
                npc.employ(null,0);
                npc.setUUID(new UUID(random.nextLong(),random.nextLong()));
                npc.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.STONE_SPEAR));
                for(var slot:SLOTS)npc.setItemSlot(slot,ItemStack.EMPTY);
                TribeLoadouts.apply(npc);
                if(culture.equals("tribesman")){
                    npc.employ(new UUID(324,1),0);
                    TribeLoadouts.enforce(npc);
                    check(npc.mercenaryInventory().isEmpty(),"No reserve on hire");
                }
                for(var slot:List.of(EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.HEAD))
                    check(!BuiltInRegistries.ITEM.getKey(npc.getItemBySlot(slot).getItem()).getPath().startsWith("netherite_"),culture);
            }
            if(npc.hired()){
                rates.add("hired_tribesman,10000,0,0,0,0,0");
                npc.setItemSlot(EquipmentSlot.MAINHAND,stack(MOD+"netherite_longsword"));
                npc.mercenaryInventory().setItem(0,stack(MOD+"netherite_hammer"));
                TribeLoadouts.enforce(npc);
                var hired=Mercenary288Cases.reload(npc);
                check(hired.hired()&&hired.getMainHandItem().is(MetalWeapons.ITEMS.get("netherite_longsword"))
                    &&hired.mercenaryInventory().getItem(0).is(RecipeCatalog.item(MOD+"netherite_hammer")),"Retain gifts");
                hired.discard();
            }
            rates.add(culture+",10000,0,0,0,0,0");npc.discard();
        }
        for(String id:RoamingTraders.RARE)check(TribeLoadouts.allowedAtSpawn(id),"Trader reserve "+id);
        for(int i=0;i<10000;i++){
            var id=new UUID(random.nextLong(),random.nextLong());
            var roll=TribeLoadouts.roll(id);
            for(Item item:List.of(TribeLoadouts.startingWeapon(random.nextInt(6)),TribeLoadouts.armor(roll.armorMetal(),true),TribeLoadouts.armor(roll.armorMetal(),false)))
                check(!BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("netherite_"),"Wandering loadout");
        }
        rates.add("trader_pool,10000,0,0,0,0,0");
        output("spawns",rates);h.succeed();
    }
}
