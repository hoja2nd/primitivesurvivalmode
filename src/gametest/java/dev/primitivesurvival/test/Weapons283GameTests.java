package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;

public final class Weapons283GameTests {
    static final String P="primitive_survival:";
    record Forge(String id,String material,int[] cells,String output){}
    static List<Forge> forges(){return List.of(new Forge("meteoric_iron_knife_blade",P+"meteoric_iron_chunk",new int[]{4},P+"meteoric_iron_knife_blade"),new Forge("meteoric_iron_longsword_blade",P+"meteoric_iron_chunk",new int[]{2,4},P+"meteoric_iron_longsword_blade"),new Forge("weapons/iron_longsword","minecraft:iron_ingot",new int[]{2,4,6},P+"iron_longsword"),new Forge("weapons/bronze_longsword",P+"bronze_ingot",new int[]{2,4,6},P+"bronze_longsword"),new Forge("weapons/bronze_knife",P+"bronze_ingot",new int[]{2,4},P+"bronze_knife"),new Forge("bronze_spear_head",P+"bronze_ingot",new int[]{4},P+"bronze_spear_head"),new Forge("bronze_axe_head",P+"bronze_ingot",new int[]{0,1,3},P+"bronze_axe_head"));}
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void allSevenLargeHearthForgesUseLiteralPhotoPositionsAndHeatBeforeOutput(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);p.getInventory().setItem(0,new ItemStack(ModItems.IRON_HAMMER));var at=h.absolutePos(new BlockPos(1,2,1));p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(at));
        for(var example:forges()){
            h.getLevel().removeBlock(at,false);h.getLevel().setBlock(at,Facilities.BLOCKS[Facilities.LARGE].defaultBlockState(),3);var b=(FacilityBlockEntity)h.getLevel().getBlockEntity(at);b.bind(p);p.containerMenu=new FacilityMenu(1,p.getInventory(),b);b.selected=P+example.id();b.setItem(10,new ItemStack(ModItems.EMBER));b.setItem(11,new ItemStack(Items.CHARCOAL,8));for(int slot:example.cells())b.setItem(slot,new ItemStack(RecipeCatalog.item(example.material())));int duration=RecipeCatalog.all().get(b.selected).get("duration").getAsInt();
            for(int i=0;i<duration-1;i++)FacilityBlockEntity.tick(h.getLevel(),at,b.getBlockState(),b);check(h,b.getItem(9).isEmpty(),"No unheated/direct hand shortcut for "+example.id());FacilityBlockEntity.tick(h.getLevel(),at,b.getBlockState(),b);check(h,b.getItem(9).is(RecipeCatalog.item(example.output()))&&b.getItem(9).getCount()==1,"Exact photographed pattern produces its requested completed item: "+example.id());for(int slot:example.cells())check(h,b.getItem(slot).isEmpty(),"Every required metal cell is consumed");
        }h.succeed();
    }
    @GameTest public void bladesAssembleByHandAndBronzeComponentsFollowTheIronAndStonePatterns(GameTestHelper h){
        for(String id:List.of("meteoric_iron/knife","weapons/meteoric_iron_longsword","bronze_axe","bronze_spear","iron_spear")){
            var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);RecipeKnowledge.learn(p,RecipeLessons.METEORIC_IRON);var row=RecipeCatalog.all().get(P+id);var recipe=RecipeCatalog.resolve(P+id,row,true);for(var m:recipe.materials())p.getInventory().add(new ItemStack(RecipeCatalog.item(m.items().iterator().next()),m.count()));check(h,HandCrafting.select(p,P+id).isEmpty()&&HandCrafting.craft(p,HandCrafting.selected(p),1,Map.of(),false).equals("crafted:1")&&p.inventoryMenu.getCarried().is(RecipeCatalog.item(recipe.result().item()))&&p.getInventory().isEmpty(),"Blade/head assembly uses existing hand crafting and consumes its exact parts: "+id);
        }check(h,ToolFunctions.of(new ItemStack(MetalWeapons.ITEMS.get("bronze_axe"))).contains("axe"),"Bronze axe has the native mining capability and recipe tool role");h.succeed();
    }
    @GameTest public void sevenSpearsKeepMeleeDamageAndEveryJavelinHasFourTimesMaximum(GameTestHelper h){
        var expected=Map.of("wooden",3f,"fire_hardened",4f,"stone",5f,"obsidian",8f,"iron",7f,"netherite",8f,"bronze",6f);
        for(var e:Javelins.ITEMS.entrySet()){var spear=new ItemStack(e.getValue().spear());check(h,CombatRules.damage(spear)==expected.get(e.getKey())&&JavelinItem.impactDamage(new ItemStack(e.getValue()))==expected.get(e.getKey())*4,"Spear and actual payload impact keep the four-times maximum: "+e.getKey());}
        check(h,CombatRules.damage(new ItemStack(MetalWeapons.ITEMS.get("bronze_axe")))==8,"Bronze axe damage is eight");
        for(String kind:List.of("iron","obsidian","fire_hardened")){var item=Javelins.ITEMS.get(kind).spear();var old=new ItemStack(item);var attrs=item.components().get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);double previous=kind.equals("fire_hardened")?4:expected.get(kind)-2;old.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,attrs.withModifierAdded(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,previous,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND));CombatRules.updateLegacyWeapon(old);check(h,CombatRules.damage(old)==expected.get(kind),"Saved old spear base attributes migrate without losing other state");}h.succeed();
    }
    @GameTest public void everyCookingRecipeSortsAfterMetalAndHasItsOwnCategory(GameTestHelper h){
        boolean food=false;int count=0;for(var e:RecipeCatalog.bookEntries().toList()){boolean cooking=RecipeBookPresentation.cooking(e.getValue());if(cooking){food=true;count++;check(h,RecipeBookPresentation.category(e.getValue()).equals("cooking"),"Food enters the cooking bookmark");}else check(h,!food,"No non-food recipe appears after cooking begins");}check(h,count>=20,"Native grilled foods and stew remain available at the end");h.succeed();
    }
}
