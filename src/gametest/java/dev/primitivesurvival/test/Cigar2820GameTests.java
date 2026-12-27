package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.tobacco.*;
import dev.primitivesurvival.crafting.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
public final class Cigar2820GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    @GameTest public void legacyUnusedCigarsMergeButKeepRealState(GameTestHelper h){
        var stack=new ItemStack(Tobacco.CIGAR,3);
        stack.set(Tobacco.FUEL,new PipeFuel(0,false,1234));
        var ops=h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var loaded=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,stack).getOrThrow()).getOrThrow();
        Tobacco.update(loaded,0);
        var fresh=new ItemStack(Tobacco.CIGAR);
        check(h,ItemStack.isSameItemSameComponents(loaded,fresh)&&loaded.getCount()==3,"Legacy unused stack");
        var named=loaded.copy();
        named.set(DataComponents.CUSTOM_NAME,Component.literal("Kept"));
        Tobacco.update(named,0);
        check(h,!ItemStack.isSameItemSameComponents(named,fresh),"Custom name");
        var used=Tobacco.ignite(loaded);
        Tobacco.extinguish(used);
        check(h,Cigars.active(used)&&!ItemStack.isSameItemSameComponents(used,loaded),"Partly used cigar");
        h.succeed();
    }

    @GameTest public void cigarUsesExactSixSeparateCellsAndHasDoubleTotalFuelWithTheSameInhaleCap(GameTestHelper h){
        var row=RecipeCatalog.all().get("primitive_survival:cigar");var recipe=RecipeCatalog.resolve("primitive_survival:cigar",row,true);var grid=new SimpleContainer(9);for(int i=3;i<6;i++)grid.setItem(i,new ItemStack(Tobacco.POWDER));for(int i=6;i<9;i++)grid.setItem(i,new ItemStack(Tobacco.DRIED));check(h,RecipeLayout.forGrid(row,recipe,grid)!=null&&RecipeCatalog.output(row,grid).is(Tobacco.CIGAR),"Three powder above three dried leaves makes one cigar");grid.clearContent();grid.setItem(4,new ItemStack(Tobacco.POWDER,3));grid.setItem(7,new ItemStack(Tobacco.DRIED,3));check(h,RecipeLayout.forGrid(row,recipe,grid)==null,"The six required cells cannot be replaced by two stacks");var p=Molar2812GameTests.player(h);var cigar=Tobacco.ignite(new ItemStack(Tobacco.CIGAR,4));check(h,cigar.getCount()==4&&cigar.getMaxStackSize()==64&&Tobacco.fuel(cigar).units()==24000&&cigar.getUseDuration(p)==200&&cigar.getItem().getBarWidth(cigar)==13,"One active cigar in a stack has double total fuel and the same ten-second inhale cap");h.succeed();
    }
    @GameTest public void bowDrillIsLastPriorityPaysExistingFiberAndWearAndRejectsMissingFiber(GameTestHelper h){
        var p=Molar2812GameTests.player(h);for(var item:List.of(Tobacco.PIPE,Tobacco.CIGAR)){
            p.getInventory().clearContent();MaterialPouch.get(p).clearContent();p.setAttached(Tobacco.LOCK,false);p.setItemInHand(InteractionHand.MAIN_HAND,item==Tobacco.PIPE?Tobacco.fill(new ItemStack(item)):new ItemStack(item,3));var drill=new ItemStack(ModItems.BOW_DRILL);p.getInventory().setItem(20,drill);p.getInventory().setItem(21,new ItemStack(ModItems.PLANT_FIBER,2));p.getInventory().setItem(22,new ItemStack(ModItems.EMBER));p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND);check(h,Tobacco.lit(p.getMainHandItem())&&drill.getDamageValue()==0&&p.getInventory().getItem(21).getCount()==2&&p.getInventory().getItem(22).isEmpty(),"Existing ember wins over bow drill without paying fiber or wear");
            p.setItemInHand(InteractionHand.MAIN_HAND,item==Tobacco.PIPE?Tobacco.fill(new ItemStack(item)):new ItemStack(item,3));p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND);check(h,Tobacco.lit(p.getMainHandItem())&&drill.getDamageValue()==1&&p.getInventory().getItem(21).getCount()==1,"Fallback creates and spends one real ember for one fiber and one drill wear");p.getInventory().getItem(21).setCount(0);p.setItemInHand(InteractionHand.MAIN_HAND,item==Tobacco.PIPE?Tobacco.fill(new ItemStack(item)):new ItemStack(item,3));check(h,!p.getMainHandItem().use(p.level(),p,InteractionHand.MAIN_HAND).consumesAction()&&drill.getDamageValue()==1,"Owning the drill alone cannot bypass the normal fiber cost");
        }h.succeed();
    }
    @GameTest public void cigarStackSplitsKeepOnlyOneActiveUnitAndDifferentActiveStacksDoNotMerge(GameTestHelper h){
        var stack=Tobacco.ignite(new ItemStack(Tobacco.CIGAR,6));stack.set(Tobacco.FUEL,new PipeFuel(12345,true,Tobacco.now()));var token=stack.get(Cigars.TOKEN);var split=stack.split(2);check(h,stack.getCount()==4&&split.getCount()==2&&!Cigars.active(stack)&&Cigars.active(split)&&Tobacco.fuel(split).units()==12345&&split.get(Cigars.TOKEN).equals(token),"Splitting transfers the sole active cigar to the returned stack without copying its fuel");var other=Tobacco.ignite(new ItemStack(Tobacco.CIGAR,2));check(h,!ItemStack.isSameItemSameComponents(other,split),"Independent active cigars retain separate identity");var ops=h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);var saved=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,split).getOrThrow()).getOrThrow();check(h,ItemStack.matches(saved,split)&&saved.get(Cigars.TOKEN).equals(token),"Count, fuel and active identity survive native persistent codec");h.succeed();
    }
    @GameTest public void finalStubDiscardsExactlyOneCigarAndHeldUseCannotIgniteItsSiblings(GameTestHelper h){
        var p=Molar2812GameTests.player(h);p.getInventory().clearContent();MaterialPouch.get(p).clearContent();var stack=Tobacco.ignite(new ItemStack(Tobacco.CIGAR,4));stack.set(Tobacco.FUEL,new PipeFuel(5,true,Tobacco.now()));p.setItemInHand(InteractionHand.MAIN_HAND,stack);p.getInventory().setItem(20,new ItemStack(ModItems.EMBER));stack.use(p.level(),p,InteractionHand.MAIN_HAND);stack.getItem().onUseTick(p.level(),p,stack,199);check(h,stack.has(Cigars.DISCARD)&&stack.getCount()==4&&p.getAttachedOrElse(Tobacco.LOCK,false),"Fuel exhaustion starts the discard animation and preserves count until it finishes");stack.set(Cigars.DISCARD,Tobacco.now()-1);Tobacco.update(stack,0);check(h,stack.getCount()==3&&!Cigars.active(stack)&&!stack.has(Cigars.TOKEN)&&!stack.getItem().isBarVisible(stack),"Discard consumes exactly the active cigar, restores ordinary count and clears the gauge");for(int i=0;i<20;i++){Tobacco.update(stack,0);stack.use(p.level(),p,InteractionHand.MAIN_HAND);}check(h,stack.getCount()==3&&!Tobacco.lit(stack)&&p.getInventory().getItem(20).is(ModItems.EMBER),"Held input does not chain-light the next cigar");p.setAttached(Tobacco.LOCK,false);stack.use(p.level(),p,InteractionHand.MAIN_HAND);check(h,Tobacco.lit(p.getMainHandItem())&&p.getMainHandItem().getCount()==3&&p.getInventory().getItem(20).isEmpty(),"A genuinely new click ignites one of the remaining cigars");h.succeed();
    }
}
