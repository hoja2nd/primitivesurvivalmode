package dev.primitivesurvival.combat;

import com.google.gson.JsonObject;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.metallurgy.Minerals;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Edge life is consumed by actual native durability loss, including mining/tool use, never by time. */
public final class Sharpening {
    private static final TagKey<Item> ELIGIBLE=TagKey.create(Registries.ITEM,Identifier.parse("primitive_survival:sharpenable"));
    private static final Identifier BONUS=Identifier.parse("primitive_survival:sharpened_edge");
    public static final int BLUE=0xFF3B9EFF;
    public static boolean eligible(ItemStack s){return !s.isEmpty()&&s.is(ELIGIBLE)
        &&!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().startsWith("netherite_")
        &&s.isDamageableItem()&&s.getDamageValue()<s.getMaxDamage();}
    public static int remaining(ItemStack s){return s.getOrDefault(ModComponents.SHARPENED_EDGE,0);}
    public static int capacity(ItemStack s){return Math.max(1,Math.min(s.getMaxDamage()-s.getDamageValue(),(int)Math.ceil(s.getMaxDamage()*MetalWeapons.data().get("edge_fraction").getAsDouble())));}
    public static boolean canSharpen(ItemStack s){return eligible(s)&&remaining(s)<capacity(s);}
    public static boolean operation(JsonObject row){return row.has("operation")&&row.get("operation").getAsString().equals("sharpen");}
    public static boolean validMaterial(JsonObject row,ItemStack s){return !operation(row)||s.is(Minerals.WHETSTONE)||canSharpen(s);}
    public static ItemStack finish(ItemStack source){
        if(!eligible(source))return ItemStack.EMPTY;var result=source.copyWithCount(1);result.set(ModComponents.SHARPENED_EDGE,capacity(source));
        var attrs=result.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
        result.set(DataComponents.ATTRIBUTE_MODIFIERS,attrs.withModifierAdded(Attributes.ATTACK_DAMAGE,new AttributeModifier(BONUS,MetalWeapons.data().get("edge_damage").getAsDouble(),AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND));
        return result;
    }
    public static void consume(ItemStack s,int actualLoss){
        if(actualLoss<=0||remaining(s)<=0)return;int next=Math.max(0,remaining(s)-actualLoss);
        if(next>0){s.set(ModComponents.SHARPENED_EDGE,next);return;}
        s.remove(ModComponents.SHARPENED_EDGE);
        var attrs=s.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,ItemAttributeModifiers.EMPTY);
        var kept=new ItemAttributeModifiers(attrs.modifiers().stream().filter(e->!e.modifier().id().equals(BONUS)).toList());
        s.set(DataComponents.ATTRIBUTE_MODIFIERS,kept);
    }
    public static int barWidth(ItemStack s){return remaining(s)<=0?0:Math.min(13,Math.max(1,(int)Math.ceil(13.0*remaining(s)/s.getMaxDamage())));}
    public static ItemStack output(JsonObject row,Container grid){if(!operation(row))return ItemStack.EMPTY;for(int i=0;i<grid.getContainerSize();i++)if(eligible(grid.getItem(i)))return finish(grid.getItem(i));return ItemStack.EMPTY;}
    public static String craft(ServerPlayer p,boolean quickMove){
        var grid=p.inventoryMenu.getCraftSlots();int weapon=-1,stone=-1,count=0;
        for(int i=0;i<9;i++){var s=grid.getItem(i);if(s.isEmpty())continue;count++;if(eligible(s))weapon=i;else if(s.is(Minerals.WHETSTONE))stone=i;}
        if(count!=2||weapon<0||stone<0)return "missing_materials_tools_or_space";
        var source=grid.getItem(weapon);if(remaining(source)>=capacity(source))return "missing_materials_tools_or_space";
        var output=finish(source);var inventory=new SimpleContainer(java.util.stream.IntStream.range(0,36).mapToObj(i->p.getInventory().getItem(i).copy()).toArray(ItemStack[]::new));
        if(quickMove){if(!dev.primitivesurvival.storage.MaterialPouch.insert(inventory,output))return "missing_materials_tools_or_space";}
        else if(!p.inventoryMenu.getCarried().isEmpty())return "missing_materials_tools_or_space";
        var worn=grid.getItem(stone).copy();int wear=worn.getOrDefault(ModComponents.POLISH_WEAR,0)+MetalWeapons.data().get("stone_wear").getAsInt();
        int maximum=dev.primitivesurvival.metallurgy.MeteoricIron.data().get("whetstone_uses").getAsInt();
        if(wear>=maximum){worn.shrink(1);worn.remove(ModComponents.POLISH_WEAR);}else worn.set(ModComponents.POLISH_WEAR,wear);
        source.shrink(1);grid.setItem(stone,worn);
        if(quickMove)for(int i=0;i<36;i++)p.getInventory().setItem(i,inventory.getItem(i));else p.inventoryMenu.setCarried(output);
        var selected=(SelectedRecipe)p.inventoryMenu;selected.primitive$batch(Math.max(0,selected.primitive$batch()-1));p.getInventory().setChanged();HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();sound(p);return "crafted:1";
    }
    public static void sound(ServerPlayer p){p.level().playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.GRINDSTONE_USE,net.minecraft.sounds.SoundSource.PLAYERS,1,1);}
    private Sharpening(){}
}
