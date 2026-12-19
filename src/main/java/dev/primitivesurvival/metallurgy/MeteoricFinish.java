package dev.primitivesurvival.metallurgy;

import com.google.gson.JsonObject;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.crafting.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.*;

/** Component-preserving finishing transaction; only successful output delivery spends acid or stone wear. */
public final class MeteoricFinish {
    public static boolean gear(ItemStack s){return s.is(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("meteoric_iron_longsword"))||s.is(MeteoricIron.ITEMS.get("meteoric_iron_knife"))||s.is(MeteoricIron.ITEMS.get("meteoric_iron_helmet"))||s.is(MeteoricIron.ITEMS.get("meteoric_iron_chestplate"))||s.is(MeteoricIron.ITEMS.get("meteoric_iron_greaves"));}
    public static boolean etched(ItemStack s){return s.getOrDefault(ModComponents.METEORIC_ETCHED,false);}
    public static boolean operation(JsonObject row){return row.has("operation")&&row.get("operation").getAsString().equals("meteor_etch");}
    public static boolean validMaterial(JsonObject row,ItemStack stack){
        if(!operation(row))return true;
        if(gear(stack))return !etched(stack);
        if(PotBrews.pot(stack))return PotBrews.content(stack).stage().equals("vinegar")&&PotBrews.content(stack).vinegarUses()>0;
        return true;
    }
    public static ItemStack finish(ItemStack source){
        if(!gear(source)||etched(source))return ItemStack.EMPTY;var output=source.copyWithCount(1);output.set(ModComponents.METEORIC_ETCHED,true);output.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true);
        String kind=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(source.getItem()).getPath();output.set(DataComponents.ITEM_MODEL,MeteoricIron.id(kind+"_etched"));
        output.set(DataComponents.ITEM_NAME,net.minecraft.network.chat.Component.translatable("item.primitive_survival."+kind+"_etched"));
        var equipped=output.get(DataComponents.EQUIPPABLE);
        if(equipped!=null)output.set(DataComponents.EQUIPPABLE,new Equippable(equipped.slot(),equipped.equipSound(),java.util.Optional.of(ResourceKey.create(EquipmentAssets.ROOT_ID,MeteoricIron.id("meteoric_iron_etched"))),equipped.cameraOverlay(),equipped.allowedEntities(),equipped.dispensable(),equipped.swappable(),equipped.damageOnHurt(),equipped.equipOnInteract(),equipped.canBeSheared(),equipped.shearingSound()));
        return output;
    }
    public static ItemStack output(JsonObject row,Container grid){if(!operation(row))return ItemStack.EMPTY;for(int i=0;i<grid.getContainerSize();i++)if(gear(grid.getItem(i)))return finish(grid.getItem(i));return ItemStack.EMPTY;}
    public static String craft(ServerPlayer p,boolean quickMove){
        var grid=p.inventoryMenu.getCraftSlots();int equipment=-1,pot=-1,stone=-1,occupied=0;
        for(int i=0;i<9;i++){var s=grid.getItem(i);if(s.isEmpty())continue;occupied++;if(gear(s)&&!etched(s))equipment=i;else if(PotBrews.pot(s))pot=i;else if(s.is(Minerals.WHETSTONE))stone=i;}
        if(occupied!=3||equipment<0||pot<0||stone<0)return "missing_materials_tools_or_space";
        var acid=grid.getItem(pot);PotBrews.tick(acid,p.level());var b=PotBrews.content(acid);if(!b.stage().equals("vinegar")||b.vinegarUses()<1||acid.getCount()!=1)return "missing_materials_tools_or_space";
        var output=finish(grid.getItem(equipment));if(output.isEmpty())return "missing_materials_tools_or_space";
        var normal=new SimpleContainer(java.util.stream.IntStream.range(0,36).mapToObj(i->p.getInventory().getItem(i).copy()).toArray(ItemStack[]::new));
        if(quickMove){if(!dev.primitivesurvival.storage.MaterialPouch.insert(normal,output))return "missing_materials_tools_or_space";}
        else if(!p.inventoryMenu.getCarried().isEmpty())return "missing_materials_tools_or_space";
        var worn=grid.getItem(stone).copy();int wear=worn.getOrDefault(ModComponents.POLISH_WEAR,0)+1;
        if(wear>=MeteoricIron.data().get("whetstone_uses").getAsInt()){worn.shrink(1);worn.remove(ModComponents.POLISH_WEAR);}else worn.set(ModComponents.POLISH_WEAR,wear);
        grid.getItem(equipment).shrink(1);grid.setItem(stone,worn);
        if(b.vinegarUses()==1)grid.setItem(pot,new ItemStack(ModItems.FIRED_POT));else PotBrews.set(acid,b.spendVinegar());
        if(quickMove)for(int i=0;i<36;i++)p.getInventory().setItem(i,normal.getItem(i));else p.inventoryMenu.setCarried(output);
        var selection=(SelectedRecipe)p.inventoryMenu;selection.primitive$batch(Math.max(0,selection.primitive$batch()-1));
        p.getInventory().setChanged();HandCrafting.refresh(p);p.inventoryMenu.broadcastChanges();dev.primitivesurvival.combat.Sharpening.sound(p);return "crafted:1";
    }
    /** Stack-compatible stone wear: one active stone lasts 4096 finishes; old stacked stones remain valid. */
    public static final class WhetstoneItem extends Item {
        public WhetstoneItem(Properties p){super(p);}
        @Override public boolean isBarVisible(ItemStack s){return s.getOrDefault(ModComponents.POLISH_WEAR,0)>0;}
        @Override public int getBarWidth(ItemStack s){return Math.clamp(Math.round(13F*(1-s.getOrDefault(ModComponents.POLISH_WEAR,0)/4096F)),0,13);}
        @Override public int getBarColor(ItemStack s){return 0x00FF00;}
    }
    private MeteoricFinish(){}
}
