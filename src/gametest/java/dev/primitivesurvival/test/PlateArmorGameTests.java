package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.equipment.BraceletGems;
import dev.primitivesurvival.equipment.PlateArmor;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class PlateArmorGameTests {
    @GameTest public void requestedUpperArmorTotalsApplyOnActualEquippedPlayer(GameTestHelper h){
        int index=0;
        for(String metal:List.of("gold","bronze","brass","iron")){
            var p=player(h);String prefix=metal.equals("gold")?"minecraft:golden_":metal.equals("iron")?"minecraft:iron_":P+metal+"_";
            p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item(prefix+"helmet")));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(item(prefix+"chestplate")));
            p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();
            check(h,p.getArmorValue()==new int[]{4,14,12,18}[index++],"Native equipped "+metal+" helmet/cuirass has requested total half-heart armor points");
        }h.succeed();
    }
    private static final String P="primitive_survival:";
    private static final List<String> METALS=List.of("copper","bronze","brass","iron","gold","tin","lead","zinc","netherite");
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    private static FacilityBlockEntity facility(GameTestHelper h,int station){var pos=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(pos,Facilities.BLOCKS[station].defaultBlockState(),3);return (FacilityBlockEntity)h.getLevel().getBlockEntity(pos);}
    private static void tick(GameTestHelper h,FacilityBlockEntity be,int n){for(int i=0;i<n;i++)FacilityBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static String id(String metal,String suffix){return (List.of("copper","iron","gold").contains(metal)||metal.equals("netherite")&&suffix.equals("ingot")?"minecraft:":P)+metal+"_"+suffix;}
    private static Item item(String id){return RecipeCatalog.item(id);}
    private static int count(ServerPlayer p,Item item){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    @GameTest public void groupedMetalBookCyclesOnlyKnownMatchingRecipes(GameTestHelper h){
        var p=player(h);
        var cards=RecipeCatalog.bookEntries().map(Map.Entry::getKey).toList();
        var metals=List.of("bronze","brass","iron","gold","copper","tin","lead","zinc");
        for(String kind:List.of("helmet","chestplate","greaves","plates","nuggets")){
            boolean armor=kind.equals("helmet")||kind.equals("chestplate")||kind.equals("greaves");
            String main=P+"bronze_"+kind;
            var ids=new ArrayList<String>();
            for(String metal:metals.subList(0,armor?4:8))ids.add(P+metal+"_"+kind);
            if(armor)ids.add(P+"meteoric_iron/"+kind);
            else ids.add(P+"netherite_"+kind);
            check(h,RecipeCatalog.bookVariants(main).equals(ids),"Declared metal order "+kind);
            check(h,cards.stream().filter(ids::contains).toList().equals(List.of(main)),"Single book card "+kind);
            for(String id:ids)check(h,RecipeCatalog.bookGroup(id).equals(main),"Manual variant links back "+id);
            var locked=RecipeKnowledge.bookRow(p,main,ids.get(1));
            check(h,locked.getAsJsonArray("book_requirements").size()==(armor?4:8),"No locked armor leaked "+kind);
            check(h,RecipeCatalog.bookChoice(main,"",ids.getLast(),v->RecipeKnowledge.bookVisible(p,v))
                .equals(main),"Prefer only permitted results "+kind);
            check(h,RecipeCatalog.bookChoice(main,"",P+"rope",v->true).equals(main),"Reject cross-group choice");
        }
        RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);
        p.getInventory().add(new ItemStack(Items.NETHERITE_INGOT));
        RecipeKnowledge.discover(p);
        for(String kind:List.of("helmet","chestplate","greaves","plates","nuggets")){
            String main=P+"bronze_"+kind;
            var ids=RecipeCatalog.bookVariants(main);
            var row=RecipeKnowledge.bookRow(p,main,ids.get(1));
            for(int step=0;step<=ids.size();step++){
                String id=ids.get(step%ids.size());
                var expected=RecipeCatalog.all().get(id);
                for(long tick:new long[]{20L*step,20L*step+19}){
                    var variant=RecipeBookPresentation.displayVariant(row,tick);
                    check(h,variant.get("book_id").getAsString().equals(id)
                        &&RecipeBookPresentation.resultItem(row,tick).equals(expected.getAsJsonObject("result").get("item").getAsString())
                        &&variant.get("materials").equals(expected.get("materials")),"Synchronized result and inputs "+id);
                }
            }
        }
        h.succeed();
    }
    @GameTest public void nineIngotFracturesRequireIronAxeAndAnyActualHammer(GameTestHelper h){
        var p=player(h);var grid=p.inventoryMenu.getCraftSlots();
        for(String m:METALS){p.getInventory().clearContent();grid.clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);grid.setItem(8,new ItemStack(item(id(m,"ingot"))));p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
            check(h,!HandCrafting.craft(p,P+m+"_nuggets",1,Map.of()).equals("crafted:1")&&grid.getItem(8).getCount()==1,"Hammer alone cannot cut "+m);
            p.getInventory().setItem(1,new ItemStack(Items.STONE_AXE));check(h,!HandCrafting.craft(p,P+m+"_nuggets",1,Map.of()).equals("crafted:1"),"Stone axe cannot replace iron axe");
            p.getInventory().setItem(1,new ItemStack(Items.IRON_AXE));p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));
            check(h,HandCrafting.craft(p,P+m+"_nuggets",1,Map.of()).equals("crafted:1"),"Any hammer and iron axe cuts "+m+" from a corner cell");
            check(h,count(p,item(id(m,"nugget")))==9&&grid.isEmpty()&&p.getInventory().getItem(0).getDamageValue()==1&&p.getInventory().getItem(1).getDamageValue()==1,"Nine fragments, exact input and both real tool wear: "+m);
        }h.succeed();
    }
    @GameTest public void goldBraceletRequiresEightNuggetsAndAnIronHammer(GameTestHelper h) {
        for (int station : new int[]{Facilities.SMALL, Facilities.LARGE}) for(var hammer:List.of(ModItems.IRON_HAMMER,ModItems.NETHERITE_HAMMER)){
            h.getLevel().removeBlock(h.absolutePos(new BlockPos(1,2,1)),false);
            var p = player(h);
            var be = facility(h,station);
            p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));
            var menu = new FacilityMenu(1,p.getInventory(),be);
            p.containerMenu = menu;
            var id = P+"gold_bracelet";
            p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));
            p.getInventory().setItem(1,new ItemStack(Items.GOLD_NUGGET,8));
            check(h,!FacilityCrafting.select(p,menu,id).isEmpty(),"Stone hammer rejected");
            var tool=new ItemStack(hammer);
            int start=hammer==ModItems.NETHERITE_HAMMER?7498:0;
            tool.setDamageValue(start);
            p.getInventory().setItem(0,tool);
            check(h,FacilityCrafting.select(p,menu,id).isEmpty(),"Book loads bracelet in either hearth");
            for (int i=0;i<9;i++) {
                int count = be.large() ? (i==4?0:1) : (i==4?8:0);
                check(h,be.getItem(i).getCount()==count,"Ring in large hearth, stack in small hearth "+i);
            }
            if (be.large()) {
                be.setItem(4,new ItemStack(Items.GOLD_NUGGET));
                check(h,be.plan()==null,"Reject filled center");
                be.setItem(4,ItemStack.EMPTY);
            }
            tick(h,be,205);
            check(h,be.getItem(9).isEmpty(),"Cold hearth cannot forge bracelet");
            be.burn=500;
            tick(h,be,200);
            check(h,be.getItem(9).is(ModItems.GOLD_BRACELET) && be.materials().stream().allMatch(i->be.getItem(i).isEmpty())
                && p.getInventory().getItem(0).getDamageValue()==start+1,"One bracelet, eight nuggets and one wear");
        }
        h.succeed();
    }

    @GameTest public void braceletSlotAndPiglinProtection(GameTestHelper h) {
        var p=player(h);
        var slot=p.inventoryMenu.getSlot(8);
        var cuff=new ItemStack(ModItems.GOLD_BRACELET);
        check(h,slot.mayPlace(cuff) && !slot.mayPlace(new ItemStack(Items.GOLDEN_BOOTS))
            && slot.getNoItemIcon().toString().equals(P+"slot_hints/bracelet"),"Dedicated bracelet slot");
        p.getInventory().setItem(0,cuff);
        check(h,!net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingSafeArmor(p),"Holding is not wearing");
        p.inventoryMenu.quickMoveStack(p,36);
        check(h,p.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GOLD_BRACELET) && p.getArmorValue()==0
            && net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingSafeArmor(p),"Shift equip grants protection without armor points");
        for (var type:List.of(net.minecraft.world.entity.EntityTypes.PIGLIN,net.minecraft.world.entity.EntityTypes.PIGLIN_BRUTE)) {
            var pig=type.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            check(h,dev.primitivesurvival.dimensions.PiglinMarket.safe(pig,p),"Protected while neutral");
            pig.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ANGRY_AT,p.getUUID());
            check(h,!dev.primitivesurvival.dimensions.PiglinMarket.safe(pig,p),"Anger not erased");
        }
        p.inventoryMenu.quickMoveStack(p,8);
        check(h,!net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingSafeArmor(p),"Removing bracelet removes passive protection");
        h.succeed();
    }
    @GameTest public void platesUseLiveIronHammerHeatAndBothHearths(GameTestHelper h){
        var p=player(h);
        for(int station:new int[]{Facilities.SMALL,Facilities.LARGE}){var be=facility(h,station);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));be.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),be);
            for(String m:METALS){be.clearContent();be.selected=P+m+"_plates";be.progress=0;be.burn=0;p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));be.setItem(4,new ItemStack(item(id(m,"ingot"))));tick(h,be,210);
                check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1,"Cold hearth cannot forge");be.burn=1000;tick(h,be,205);check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1,"Stone hammer cannot forge plates station="+station+" metal="+m+" result="+be.getItem(9)+" selected="+be.selected);
                p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));be.progress=0;tick(h,be,199);check(h,be.getItem(9).isEmpty(),"No early plate result");
                p.getInventory().setItem(0,ItemStack.EMPTY);tick(h,be,5);check(h,be.getItem(9).isEmpty()&&be.getItem(4).getCount()==1,"Removed owned tool blocks completion");
                p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));tick(h,be,200);check(h,be.getItem(9).is(item(P+m+"_plate"))&&be.getItem(9).getCount()==(m.equals("iron")?2:4)&&be.getItem(4).isEmpty(),"Correct yield in station="+station+" metal="+m);
                check(h,p.getInventory().getItem(0).getDamageValue()==1,"One forging wears only the real iron hammer once");
            }
        }h.succeed();
    }
    @GameTest public void eightArmorPatternsUseLargeHearthAndKeepNativeComponents(GameTestHelper h){
        var p=player(h);var small=facility(h,Facilities.SMALL);check(h,!small.supports(RecipeCatalog.all().get(P+"bronze_helmet")),"Small hearth rejects armor");var be=facility(h,Facilities.LARGE);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));be.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),be);
        for(String m:List.of("bronze","brass","iron","gold"))for(String kind:List.of("helmet","chestplate")){
            be.clearContent();be.progress=0;be.burn=2000;be.selected=P+m+"_"+kind;p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
            var row=RecipeCatalog.all().get(be.selected);var recipe=RecipeCatalog.resolve(be.selected,row,true);be.setItem(4,new ItemStack(item(P+m+"_plate"),recipe.materials().getFirst().count()));check(h,be.plan()==null,"Stacking plates cannot replace vanilla armor layout");be.clearContent();
            for(var cell:RecipeLayout.cells(row,0,recipe.materials()))be.setItem(cell.slot(),new ItemStack(item(P+m+"_plate")));
            check(h,be.plan()!=null,"Native pattern is accepted for "+m+" "+kind);tick(h,be,be.duration()-1);check(h,be.getItem(9).isEmpty(),"Armor waits full data-defined duration");tick(h,be,1);
            var result=be.getItem(9);var expected=item((m.equals("iron")||m.equals("gold")?"minecraft:":P)+(m.equals("gold")?"golden":m)+"_"+kind);
            check(h,result.is(expected)&&result.getCount()==1&&be.materials().stream().allMatch(s->be.getItem(s).isEmpty()),"Correct armor and exact plate consumption");
            check(h,result.getMaxStackSize()==1&&result.isDamageableItem()&&result.has(DataComponents.EQUIPPABLE)&&result.has(DataComponents.ATTRIBUTE_MODIFIERS),"Native equipping, attributes, nonstacking and durability");
            var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());var restored=(FacilityBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),tag,h.getLevel().registryAccess());check(h,ItemStack.isSameItemSameComponents(restored.getItem(9),result),"Real block entity save codec retains finished armor");
        }
        check(h,PlateArmor.ITEMS.keySet().stream().noneMatch(n->n.endsWith("boots")||n.endsWith("leggings")),"No new boots/leggings items");h.succeed();
    }
    @GameTest public void realEquippedArmorReducesDamageAndWearsNatively(GameTestHelper h){
        var p=player(h);p.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item(P+"bronze_helmet")));p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(item(P+"bronze_chestplate")));
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();p.setInvulnerableTime(0);var wolf=net.minecraft.world.entity.EntityTypes.WOLF.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);wolf.setPos(p.position().add(0,0,2));float before=p.getHealth();p.hurtServer(h.getLevel(),p.damageSources().mobAttack(wolf),10);float damage=before-p.getHealth();check(h,damage>0&&damage<10,"Actual native armor mitigates animal damage: "+damage);
        check(h,p.getItemBySlot(EquipmentSlot.HEAD).getDamageValue()>0&&p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()>0,"Actual native damage wears both pieces");
        check(h,p.getItemBySlot(EquipmentSlot.LEGS).isEmpty()&&p.getItemBySlot(EquipmentSlot.FEET).isEmpty(),"No legs/feet armor inserted");h.succeed();
    }
    @GameTest public void automaticPlatesNeverStealFromAlloyOrReusableCoinMold(GameTestHelper h){
        var p=player(h);var be=facility(h,Facilities.LARGE);p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));be.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),be);p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
        be.burn=1000;be.setItem(4,new ItemStack(Items.IRON_INGOT));tick(h,be,200);check(h,be.getItem(9).is(item(P+"iron_plate"))&&be.getItem(9).getCount()==2,"Loose ingot defaults to plates with an owned iron hammer");
        be.clearContent();be.selected="";be.progress=0;be.burn=1000;be.setItem(3,new ItemStack(Items.COPPER_INGOT));be.setItem(5,new ItemStack(Minerals.TIN_NUGGET));tick(h,be,240);check(h,be.getItem(9).is(Minerals.BRONZE_INGOT),"Iron hammer never lets plate fallback steal an alloy input");
        be.clearContent();be.selected="";be.progress=0;be.burn=1000;be.setItem(3,new ItemStack(Items.GOLD_INGOT));be.setItem(5,new ItemStack(Minerals.COIN_MOLD));tick(h,be,240);check(h,be.getItem(9).is(Minerals.GOLD_COIN)&&be.getItem(9).getCount()==9&&be.getItem(5).getCount()==1,"Gold with a reusable mold still makes nine coins even while iron hammer is owned");h.succeed();
    }
    @GameTest public void gemOrderCapacityAndConsumption(GameTestHelper h){
        var p=player(h);
        var menu=p.inventoryMenu;
        var grid=menu.getCraftSlots();
        var bracelet=new ItemStack(ModItems.GOLD_BRACELET);
        bracelet.set(DataComponents.CUSTOM_NAME,Component.literal("Band"));
        grid.setItem(1,new ItemStack(Items.DIAMOND));
        grid.setItem(4,bracelet);
        grid.setItem(7,new ItemStack(Items.EMERALD,2));
        RecipeKnowledge.discover(p);
        HandCrafting.refresh(p);
        var three=List.of("minecraft:diamond","minecraft:emerald","minecraft:emerald");
        check(h,BraceletGems.stones(menu.getResultSlot().getItem()).equals(three),"Preview preserves order and duplicates");
        String id=P+"bracelet_gems";
        check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1") && grid.isEmpty(),"Spent exact counts");
        var partial=menu.getCarried();
        check(h,BraceletGems.stones(partial).equals(three)&&partial.getHoverName().getString().equals("Band"),"Keep prior components");
        menu.setCarried(ItemStack.EMPTY);
        grid.setItem(0,partial);
        grid.setItem(1,new ItemStack(Items.DIAMOND,14));
        HandCrafting.refresh(p);
        check(h,menu.getResultSlot().getItem().isEmpty()&&!HandCrafting.craft(p,id,1,Map.of(),false).startsWith("crafted")
            &&grid.getItem(1).getCount()==14&&BraceletGems.stones(grid.getItem(0)).equals(three),"No overfill or loss");
        grid.setItem(1,new ItemStack(Items.DIAMOND,12));
        grid.setItem(3,new ItemStack(Items.AMETHYST_SHARD));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1") && grid.isEmpty(),"Append 13 gems");
        var full=menu.getCarried();
        var lines=new ArrayList<Component>();
        BraceletGems.tooltip(BraceletGems.stones(full),lines);
        var expected=new ArrayList<>(three);
        expected.addAll(Collections.nCopies(12,"minecraft:diamond"));
        expected.add("minecraft:amethyst_shard");
        check(h,BraceletGems.stones(full).equals(expected)
            && lines.stream().map(Component::getString).toList().equals(List.of(
                Items.DIAMOND.getDefaultInstance().getHoverName().getString()+" x13",
                Items.EMERALD.getDefaultInstance().getHoverName().getString()+" x2",
                Items.AMETHYST_SHARD.getDefaultInstance().getHoverName().getString())),
                "Only gem names and repeated counts, ordered by first use");
        menu.setCarried(ItemStack.EMPTY);
        grid.setItem(0,full);
        grid.setItem(2,new ItemStack(Items.AMETHYST_SHARD));
        HandCrafting.refresh(p);
        check(h,menu.getResultSlot().getItem().isEmpty(),"Full band cannot be reset");
        grid.setItem(0,new ItemStack(ModItems.GOLD_BRACELET));
        grid.setItem(2,new ItemStack(Items.DIAMOND,16));
        HandCrafting.refresh(p);
        check(h,HandCrafting.craft(p,id,1,Map.of(),false).equals("crafted:1") && grid.isEmpty()
            && BraceletGems.stones(menu.getCarried()).equals(Collections.nCopies(16,"minecraft:diamond")),
            "A single stack fills all sixteen positions");
        h.succeed();
    }

    @GameTest public void forgeAndEquipGreaves(GameTestHelper h){
        var p=player(h);
        var small=facility(h,Facilities.SMALL);
        check(h,!small.supports(RecipeCatalog.all().get(P+"bronze_greaves")),"Large hearth only");
        var be=facility(h,Facilities.LARGE);
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()));
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        be.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),be);
        for(String metal:List.of("bronze","brass","iron","gold","meteoric_iron")){
            boolean meteor=metal.equals("meteoric_iron");
            String key=P+metal+"_greaves";
            be.clearContent();be.progress=0;be.burn=2000;be.selected=meteor?P+"meteoric_iron/greaves":key;
            if(meteor){
                check(h,!RecipeKnowledge.permits(p,be.selected),"Learn meteoric working first");
                RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);
            }
            p.getInventory().clearContent();
            for(int slot:metal.equals("iron")?new int[]{0,2}:new int[]{0,2,3,5})be.setItem(slot,new ItemStack(item(P+metal+(meteor?"_chunk":"_plate"))));
            check(h,be.plan()==null,"Old all-metal pattern rejected "+metal);
            be.setItem(1,new ItemStack(Items.LEAD,2));
            check(h,be.plan()==null,"Each lace needs its own cell "+metal);
            be.setItem(1,new ItemStack(Items.LEAD));
            be.setItem(4,new ItemStack(Items.LEATHER));
            check(h,be.plan()==null,"Raw hide cannot replace the second lace "+metal);
            be.setItem(4,new ItemStack(Items.LEAD));
            check(h,be.plan()!=null && be.plan().crafted()==0,"No output without iron hammer "+metal);
            p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));
            check(h,be.plan()!=null && be.plan().crafted()==1,"Forge "+metal);
            tick(h,be,be.duration());
            var result=be.getItem(9).copy();
            check(h,result.is(item(key))&&be.materials().stream().allMatch(i->be.getItem(i).isEmpty())
                &&p.getInventory().getItem(0).getDamageValue()==1,"Four metal pieces, two leads and hammer wear "+metal);
            if(meteor){
                result=MeteoricFinish.finish(result);
                check(h,MeteoricFinish.etched(result)&&result.is(item(key)),"Etched greaves");
            }
            p.setItemSlot(EquipmentSlot.LEGS,result);
            p.doTick();
            double armor=p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            double expected=switch(metal){case "gold"->1;case "brass"->2;case "meteoric_iron"->4;default->3;};
            check(h,armor==expected && p.getArmorValue()==expected,"Equipped "+metal+" armor "+armor);
            check(h,net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingSafeArmor(p)==metal.equals("gold"),"Only gold pacifies");
            if(metal.equals("gold")){
                var wolf=net.minecraft.world.entity.EntityTypes.WOLF.create(h.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                wolf.setPos(p.position().add(0,0,2));
                p.setInvulnerableTime(0);
                float before=p.getHealth();
                p.hurtServer(h.getLevel(),p.damageSources().mobAttack(wolf),10);
                float dealt=before-p.getHealth();
                check(h,Math.abs(dealt-9.92F)<.001F,"One gold armor point reduces a ten-point hit to 9.92, got "+dealt);
            }
        }
        h.succeed();
    }
}
