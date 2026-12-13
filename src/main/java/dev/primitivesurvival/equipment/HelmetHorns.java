package dev.primitivesurvival.equipment;

import com.google.gson.JsonObject;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** Cosmetic, persistent additions to the original helmet stack. No entity attributes or dimensions. */
public final class HelmetHorns {
    public static boolean operation(JsonObject row){return row.has("operation")&&row.get("operation").getAsString().equals("helmet_horns");}
    public static String kind(ItemStack stack) {
        var kind = stack.getOrDefault(ModComponents.HELMET_HORNS, "");
        if (kind.equals("goat")) return "mouflon"; // Decoration from 0.28.80.
        return horn(kind) != null ? kind : "";
    }
    public static boolean eligible(ItemStack s){var eq=s.get(DataComponents.EQUIPPABLE);return !s.isEmpty()&&s.is(ItemTags.HEAD_ARMOR)&&eq!=null&&eq.slot()==EquipmentSlot.HEAD&&!s.has(ModComponents.HELMET_HORNS)&&!s.has(ModComponents.HELMET_HIDE);}
    private static Item horn(String kind) {
        return switch (kind) {
            case "aurochs" -> dev.primitivesurvival.combat.Archery.HORN;
            case "deer" -> ModItems.ANTLER;
            case "mouflon" -> ModItems.MOUFLON_HORN;
            default -> null;
        };
    }
    public static boolean validMaterial(JsonObject row, ItemStack stack) {
        if (!operation(row) || eligible(stack) || stack.is(ModItems.RESIN)) return true;
        Item material = horn(row.get("horns").getAsString());
        return material != null && stack.is(material);
    }
    public static ItemStack finish(ItemStack source,String kind){if(!eligible(source)||horn(kind)==null)return ItemStack.EMPTY;var result=source.copyWithCount(1);result.set(ModComponents.HELMET_HORNS,kind);return result;}
    private record Layout(int helmet, int resin) {}
    private static Layout layout(Container grid,String kind){
        Item material = horn(kind);
        if(grid.getContainerSize()<9||material==null)return null;
        for(int middle:new int[]{1,4,7}){
            if(!eligible(grid.getItem(middle))||!grid.getItem(middle-1).is(material)||!grid.getItem(middle+1).is(material))continue;
            int resin = -1;
            for (int i = 0; i < 9; i++) {
                var stack = grid.getItem(i);
                if (stack.isEmpty() || Math.abs(i - middle) <= 1) continue;
                if (resin >= 0 || Math.abs(i - middle) != 3 || !stack.is(ModItems.RESIN)) return null;
                resin = i;
            }
            if (resin >= 0) return new Layout(middle, resin);
        }
        return null;
    }
    public static ItemStack output(JsonObject row,Container grid){
        if(!operation(row))return ItemStack.EMPTY;
        var kind=row.get("horns").getAsString();
        var layout=layout(grid,kind);
        return layout==null?ItemStack.EMPTY:finish(grid.getItem(layout.helmet()),kind);
    }
    public static String craft(ServerPlayer p,JsonObject row,boolean quickMove){
        var grid=p.inventoryMenu.getCraftSlots();var kind=row.get("horns").getAsString();var layout=layout(grid,kind);
        if(layout==null||!RecipeLessons.allowsMaterial(p,row,grid.getItem(layout.helmet())))return "wrong_layout";
        int middle=layout.helmet();
        return HandCrafting.commitSingleGridResult(p,finish(grid.getItem(middle),kind),quickMove,middle-1,middle,middle+1,layout.resin());
    }
    private HelmetHorns(){}
}
