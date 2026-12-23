package dev.primitivesurvival.tribes;
import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.equipment.PlateArmor;
import java.util.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** One deterministic roll per native NPC, persisted by its owning entity. Never restock on load. */
public final class TribeLoadouts {
    public record Roll(boolean armor,boolean metal,boolean obsidian,String armorMetal,int pieces,int weapon){}
    public static Roll roll(UUID id){var r=new Random(id.getMostSignificantBits()^Long.rotateLeft(id.getLeastSignificantBits(),17));boolean armor=r.nextInt(100)<3;return new Roll(armor,armor||r.nextInt(10)==0,!armor&&r.nextInt(5)==0,List.of("bronze","bronze","brass","iron","gold").get(r.nextInt(5)),1+r.nextInt(3),r.nextInt(6));}
    public static boolean metal(ItemStack stack){return MetalEquipmentValue.weapon(stack);}
    public static List<Item> startingWeapons(){return List.of(ModItems.IRON_KNIFE,MetalWeapons.ITEMS.get("bronze_knife"),MetalWeapons.ITEMS.get("bronze_longsword"),MetalWeapons.ITEMS.get("iron_longsword"),Items.IRON_AXE,Items.IRON_SPEAR);}
    public static Item startingWeapon(int index){return startingWeapons().get(index);}
    public static boolean allowedAtSpawn(String id){
        return !id.substring(id.indexOf(':')+1).startsWith("netherite_");
    }
    public static Item armor(String metal,boolean head){
        if(!allowedAtSpawn(metal+"_helmet"))throw new IllegalArgumentException("Invalid starting armor "+metal);
        return metal.equals("iron")?(head?Items.IRON_HELMET:Items.IRON_CHESTPLATE):metal.equals("gold")?(head?Items.GOLDEN_HELMET:Items.GOLDEN_CHESTPLATE):PlateArmor.ITEMS.get(metal+(head?"_helmet":"_chestplate"));}
    public static void apply(TribeNpc n){
        if(n.barbarian()||n.legacy())return;var r=roll(n.getUUID());
        if(r.metal()){n.archer(false);n.stowOffhand();n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(startingWeapon(r.weapon())));}
        else if(r.obsidian()){n.archer(false);n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(List.of(ModItems.OBSIDIAN_KNIFE,ModItems.OBSIDIAN_AXE,ModItems.OBSIDIAN_SPEAR).get(r.weapon()%3)));}
        if(r.armor()){if((r.pieces()&1)!=0)n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(armor(r.armorMetal(),true)));if((r.pieces()&2)!=0)n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(armor(r.armorMetal(),false)));}
    }
    public static void enforce(TribeNpc n){
        if(n.hired()||n.drinkingMedicine())return;
        if(n.barbarian()||n.legacy())return;
        if(!n.getItemBySlot(EquipmentSlot.HEAD).isEmpty()||!n.getItemBySlot(EquipmentSlot.CHEST).isEmpty()){n.archer(false);n.stowOffhand();if(!metal(n.getMainHandItem())&&!(n.meleeWeaponExhausted()&&n.getMainHandItem().isEmpty())){n.stowWeapon();n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(startingWeapon(roll(n.getUUID()).weapon())));}}
        if(n.ranged()&&!n.hasArrows())n.useStoneDagger();
    }
}
