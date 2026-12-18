package dev.primitivesurvival.furnace;

import com.google.gson.*;
import java.util.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.network.HandPayloads;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PrimitiveFurnaces {
    public static final int[] FUEL_SLOTS = {1,3,4,5,6,7,8,9,10,11};
    private static final CraftingEngine ENGINE = new CraftingEngine();
    public static boolean fuel(ItemStack stack) { return Embers.is(stack) || stack.has(net.minecraft.core.component.DataComponents.COOKING_FUEL); }
    public static boolean netherMaterial(ItemStack stack) {
        return stack.is(Items.NETHERRACK) || NetherHeat.soul(stack);
    }
    public static boolean netherFuel(Level level,ItemStack stack) {
        return level!=null && level.dimension()==Level.NETHER && netherMaterial(stack) && !dev.primitivesurvival.difficulty.PrimitiveDifficulty.realistic(level);
    }
    public static boolean acceptsFuel(Level level,ItemStack stack) {
        if(level!=null&&dev.primitivesurvival.difficulty.EraContent.denied(level,stack))return false;
        return netherMaterial(stack) ? netherFuel(level,stack) : fuel(stack);
    }
    public static boolean hasEmber(net.minecraft.world.Container container) {
        for(int i = 0; i < container.getContainerSize(); i++) if(Embers.is(container.getItem(i))) return true;
        return false;
    }
    public static boolean canPlace(net.minecraft.world.Container container, int slot, ItemStack stack) {
        return canPlace(container,slot,stack,container instanceof FurnaceBlockEntity be ? be.getLevel() : null);
    }
    public static boolean canPlace(net.minecraft.world.Container container,int slot,ItemStack stack,Level level) {
        if(slot < 0 || slot >= container.getContainerSize() || slot == 2) return false;
        if(slot == 0) return !Embers.is(stack);
        return acceptsFuel(level,stack) && (!Embers.is(stack) || !hasEmber(container));
    }
    public static boolean burning(FurnaceBlockEntity furnace) { return ((FurnaceAccess)furnace).primitive$data().get(0) > 0; }
    private static CraftingEngine.Stack stack(ItemStack item, ItemStack output) {
        return new CraftingEngine.Stack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString(), item.getCount(), 0, 0,
            item.getMaxStackSize(), Set.of(), false, ItemStack.isSameItemSameComponents(item, output));
    }
    private static CraftingEngine.Result plan(FurnaceBlockEntity furnace, JsonObject row) {
        var recipe = RecipeCatalog.resolve("furnace", row, true);
        var output = RecipeCatalog.item(recipe.result().item()).getDefaultInstance();
        return ENGINE.craft(List.of(stack(furnace.getItem(0), output), stack(furnace.getItem(2), output)), recipe, 1,
            Map.of(), Set.of("furnace"), new CraftingEngine.Scope(Set.of(0), Set.of(), Set.of(1)));
    }
    private static boolean matches(ItemStack input, JsonObject row) {
        return row != null && row.has("native_recipe") && !input.isEmpty() &&
            RecipeCatalog.resolve("furnace", row, true).materials().getFirst().items().contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(input.getItem()).toString());
    }
    public static void tick(ServerLevel level, BlockPos pos, BlockState state, FurnaceBlockEntity furnace) {
        var access = (FurnaceAccess)furnace; var data = access.primitive$data();
        Embers.tick(furnace.getItem(0), level); Embers.tick(furnace.getItem(2), level);
        boolean wasLit = data.get(0) > 0;
        if (wasLit) data.set(0, data.get(0) - 1);
        boolean hasEmber = false;
        for(int slot : FUEL_SLOTS) if(Embers.is(furnace.getItem(slot))) {
            if (wasLit) Embers.maintain(furnace.getItem(slot)); else Embers.tick(furnace.getItem(slot), level);
            if(!furnace.getItem(slot).isEmpty()) hasEmber = true;
        }
        // A one-tick heat source cannot leave banked burn time when the rock is removed.
        boolean soul=false;
        if(hasEmber && data.get(0)<=0 && level.dimension()==Level.NETHER) for(int slot:FUEL_SLOTS) {
            if(!netherFuel(level,furnace.getItem(slot)))continue;
            soul=NetherHeat.soul(furnace.getItem(slot));
            data.set(0,1); data.set(1,1);
            break;
        }
        if(data.get(0) <= 0 && hasEmber) for(int slot : FUEL_SLOTS) {
            var fuel = furnace.getItem(slot);
            if(Embers.is(fuel) || fuel.isEmpty() || netherMaterial(fuel)) continue;
            int duration = access.primitive$duration(level, fuel);
            if(duration <= 0) continue;
            data.set(0, duration); data.set(1, duration);
            var remainder = fuel.getItem().getCraftingRemainder();
            fuel.shrink(1);
            if(remainder != null) {
                var stack = remainder.create();
                if(fuel.isEmpty()) furnace.setItem(slot, stack); else Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
            break;
        }
        boolean lit = data.get(0) > 0;
        for(int slot : FUEL_SLOTS) if(Embers.is(furnace.getItem(slot))) {
            if(lit) Embers.maintain(furnace.getItem(slot));
            else if(wasLit) Embers.resume(furnace.getItem(slot), level);
        }
        var row = RecipeCatalog.forLevel(level).get(access.primitive$recipe());
        // Keep a matching book choice. Manual/hopper input can select a compatible native smelting recipe.
        if(!furnace.getItem(0).isEmpty() && !matches(furnace.getItem(0), row)) {
            String choice = RecipeCatalog.forLevel(level).entrySet().stream().filter(e -> matches(furnace.getItem(0), e.getValue()))
                .map(Map.Entry::getKey).sorted().findFirst().orElse("");
            if(!choice.equals(access.primitive$recipe())) { access.primitive$recipe(choice); data.set(2, 0); }
            row = RecipeCatalog.forLevel(level).get(choice);
        }
        if(lit && row != null && row.has("native_recipe") && plan(furnace, row).crafted() == 1) {
            data.set(3, Math.max(1, row.get("cooking_time").getAsInt()));
            data.set(2, data.get(2) + 1);
            if(data.get(2) >= data.get(3)) {
                var result = plan(furnace, row);
                var input = furnace.getItem(0);
                if (input.is(ModItems.SUGAR_CANE_JUICE_BOWL)) furnace.setItem(0, new ItemStack(ModItems.FIRED_BOWL));
                else input.shrink(1);
                var next = result.inventory().get(1);
                var output = RecipeCatalog.item(next.item()).getDefaultInstance(); output.setCount(next.count()); furnace.setItem(2, output);
                level.recipeAccess().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                    net.minecraft.resources.Identifier.parse(row.get("native_recipe").getAsString()))).ifPresent(furnace::setRecipeUsed);
                data.set(2, 0);
            }
        } else data.set(2, Math.max(0, data.get(2) - 2));
        var fireState=NetherHeat.state(state,lit,soul);
        if(state!=fireState)level.setBlockAndUpdate(pos,fireState);
        furnace.setChanged();
    }
    public static String select(ServerPlayer player, PrimitiveFurnaceMenu menu, String id) {
        RecipeKnowledge.discover(player);
        id=RecipeCatalog.bookChoice(id,((FurnaceAccess)menu.furnace()).primitive$recipe(),v->{var option=RecipeCatalog.forLevel(player.level()).get(v);return option!=null&&RecipeKnowledge.known(player).contains(v)&&RecipeKnowledge.bookVisible(player,v)&&HandCrafting.canPrepare(player,RecipeCatalog.resolve(v,option,true),menu.furnace(),Set.of(0),Set.of());});
        var row = RecipeCatalog.forLevel(player.level()).get(id);
        if(row == null || !row.has("native_recipe") || !row.get("station").getAsString().equals("furnace")) return "missing_station";
        RecipeKnowledge.discover(player);
        if(!RecipeKnowledge.known(player).contains(id)||!RecipeKnowledge.bookVisible(player,id)) return "locked_recipe";
        var furnace = menu.furnace(); var access = (FurnaceAccess)furnace;
        var recipe = RecipeCatalog.resolve(id, row, true);
        var valid = recipe.materials().getFirst().items();
        List<ItemStack> candidates = new ArrayList<>();
        candidates.add(furnace.getItem(0).copy());
        for(int i = 0; i < 54; i++) candidates.add(MaterialPouch.get(player).getItem(i).copy());
        for(int i = 0; i < 36; i++) candidates.add(player.getInventory().getItem(i).copy());
        boolean same = id.equals(access.primitive$recipe());
        int wanted = same ? Math.min(64, candidates.getFirst().getCount() + 1) : 1;
        ItemStack prepared = ItemStack.EMPTY; int remaining = wanted;
        for(var candidate : candidates) {
            if(!valid.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(candidate.getItem()).toString()) ||
                (!prepared.isEmpty() && !ItemStack.isSameItemSameComponents(prepared, candidate))) continue;
            int take = Math.min(remaining, candidate.getCount());
            if(prepared.isEmpty()) prepared = candidate.copyWithCount(take); else prepared.grow(take);
            candidate.shrink(take); remaining -= take; if(remaining == 0) break;
        }
        if(remaining > 0 || prepared.getCount() > prepared.getMaxStackSize()) return same && !furnace.getItem(0).isEmpty() ? "" : "missing_materials_tools_or_space";
        var pouch = new SimpleContainer(candidates.subList(1,55).toArray(ItemStack[]::new));
        var inventory = new SimpleContainer(candidates.subList(55,91).toArray(ItemStack[]::new));
        var leftover = candidates.getFirst();
        MaterialPouch.insert(inventory, leftover);
        if(!MaterialPouch.insert(pouch, leftover)) return "missing_materials_tools_or_space";
        for(int i = 0; i < 54; i++) MaterialPouch.get(player).setItem(i, pouch.getItem(i));
        for(int i = 0; i < 36; i++) player.getInventory().setItem(i, inventory.getItem(i));
        furnace.setItem(0, prepared);
        if(!same) access.primitive$data().set(2, 0);
        access.primitive$recipe(id); furnace.setChanged(); menu.broadcastChanges();
        return "";
    }
    public static void request(ServerPlayer player, JsonObject request) {
        if(!player.isAlive() || player.isSpectator() || !(player.containerMenu instanceof PrimitiveFurnaceMenu menu) || !menu.stillValid(player)) return;
        String status = "";
        if(request.has("select")) status = select(player, menu, request.get("select").getAsString());
        RecipeKnowledge.discover(player);
        var message = new JsonObject(); message.addProperty("status", status);
        message.addProperty("station", "furnace");
        message.addProperty("selected", RecipeCatalog.bookGroup(((FurnaceAccess)menu.furnace()).primitive$recipe()));
        var recipes = new JsonArray();
        RecipeCatalog.bookEntries().forEach(e -> {
            if(!e.getValue().has("native_recipe") || !e.getValue().get("station").getAsString().equals("furnace") || RecipeCatalog.bookVariants(e.getKey()).stream().noneMatch(RecipeKnowledge.known(player)::contains)) return;
            String active=RecipeCatalog.bookChoice(e.getKey(),((FurnaceAccess)menu.furnace()).primitive$recipe(),v->RecipeKnowledge.known(player).contains(v)&&RecipeKnowledge.bookVisible(player,v)&&HandCrafting.canPrepare(player,RecipeCatalog.resolve(v,RecipeCatalog.forLevel(player.level()).get(v),true),menu.furnace(),Set.of(0),Set.of()));
            active = RecipeKnowledge.visibleVariant(player, e.getKey(), active);
            if (active.isEmpty()) return;
            var row = RecipeKnowledge.bookRow(player,e.getKey(),active);
            row.addProperty("available", HandCrafting.canPrepare(player, RecipeCatalog.resolve(active, row, true),menu.furnace(),Set.of(0),Set.of()));
            recipes.add(row);
        });
        message.add("recipes", recipes);
        ServerPlayNetworking.send(player, new HandPayloads.Sync(message.toString()));
    }
}
