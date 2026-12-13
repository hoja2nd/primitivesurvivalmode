package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.crafting.*;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;

/** Literal screenshot positions, independent of the production JSON/generator. */
final class Recipe282Cases {
    static final String P="primitive_survival:",B=P+"branch",T=P+"thick_branch",R=P+"rope",F="minecraft:feather",C="minecraft:clay_ball",S=P+"chert_flake",O=P+"obsidian_flake";
    record Case(String name,String[] cells){
        String id(){return P+name;}
        Item output(){return RecipeCatalog.item(P+name.substring(name.lastIndexOf('/')+1));}
    }
    static Case row(String name,String... cells){if(cells.length!=9)throw new IllegalArgumentException();return new Case(name,cells);}
    static List<Case> all(){
        var cases=new ArrayList<>(List.of(
            row("clay_pot","","","",C,"",C,C,C,C),
            row("stone_axe","","","",S,B,R,"","",""),
            row("obsidian_axe","","","",O,B,R,"","",""),
            row("bow_drill","",P+"sandstone_pebble","","",B,R,"minecraft:oak_planks",P+"pine_planks",P+"yew_planks"),
            row("campfire","","","",T,P+"plant_fiber",T,T,T,T),
            row("stone_spear","",S,R,"",T,"","","",""),
            row("obsidian_spear","",O,R,"",T,"","","",""),
            row("archery/stone_arrow","","",S,F,B,"",F,F,""),
            row("archery/longbow","","","",R,P+"yew_branch","","","",""),
            row("archery/horn_bow","",P+"aurochs_horn","",R,P+"resin","","",P+"aurochs_horn",""),
            row("brewing/copper_still","",P+"copper_plate","",P+"copper_plate","",P+"copper_plate",P+"copper_plate",P+"copper_plate",P+"copper_plate")));
        for(var kind:List.of("wooden","fire_hardened","stone","obsidian","iron")){
            String spear=Set.of("wooden","iron").contains(kind)?"minecraft:"+kind+"_spear":P+kind+"_spear";
            cases.add(row(kind+"_javelin","",F,spear,R,F,F,P+"atlatl",P+"resin",""));
        }return cases;
    }
    static void reset(ServerPlayer p){p.getInventory().clearContent();p.inventoryMenu.getCraftSlots().clearContent();p.inventoryMenu.setCarried(ItemStack.EMPTY);dev.primitivesurvival.storage.MaterialPouch.get(p).clearContent();}
    static void tools(ServerPlayer p,Case c){
        if(c.name.equals("archery/horn_bow"))RecipeKnowledge.learn(p,RecipeLessons.HORN_BOW);
        if(c.name.endsWith("_axe")||c.name.equals("archery/longbow"))p.getInventory().setItem(0,new ItemStack(ModItems.STONE_KNIFE));
        if(c.name.equals("brewing/copper_still"))p.getInventory().setItem(0,new ItemStack(ModItems.STONE_HAMMER));
    }
    static void manual(ServerPlayer p,Case c){reset(p);tools(p,c);for(int i=0;i<9;i++)if(!c.cells[i].isEmpty())p.inventoryMenu.getCraftSlots().setItem(i,new ItemStack(RecipeCatalog.item(c.cells[i])));HandCrafting.refresh(p);}
    static void supplies(ServerPlayer p,Case c){reset(p);tools(p,c);for(String id:c.cells)if(!id.isEmpty())if(!p.getInventory().add(new ItemStack(RecipeCatalog.item(id))))throw new AssertionError("Fixture inventory has space");p.inventoryMenu.broadcastChanges();}
    static boolean matches(ServerPlayer p,Case c){
        var grid=p.inventoryMenu.getCraftSlots();var planks=new HashSet<String>();
        for(int i=0;i<9;i++){
            var s=grid.getItem(i);if(c.name.equals("bow_drill")&&i>=6){if(s.getCount()!=1)return false;planks.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString());continue;}
            if(c.cells[i].isEmpty()){if(!s.isEmpty())return false;}else if(s.getCount()!=1||!s.is(RecipeCatalog.item(c.cells[i])))return false;
        }
        return !c.name.equals("bow_drill")||planks.equals(Set.of("minecraft:oak_planks",P+"pine_planks",P+"yew_planks"));
    }
}
