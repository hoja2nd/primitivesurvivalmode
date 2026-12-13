package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.metallurgy.Minerals;
import dev.primitivesurvival.world.Geology;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

public final class Halite2850GameTests {
    @GameTest public void allCorrectToolsAndEnchantmentsYieldOnlyFourToNineHalitePowder(GameTestHelper h){
        var p=h.makeMockServerPlayer(GameType.SURVIVAL);var at=h.absolutePos(new BlockPos(2,2,2));var state=Geology.ORES.get("halite_ore").defaultBlockState();var quantities=new TreeSet<Integer>();int samples=0;
        for(var item:List.of(ModItems.STONE_HAMMER,ModItems.IRON_HAMMER,Items.STONE_PICKAXE,Items.IRON_PICKAXE,Items.DIAMOND_PICKAXE,Items.NETHERITE_PICKAXE))for(int enchant=0;enchant<3;enchant++){
            var tool=new ItemStack(item);if(enchant>0)tool.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchant==1?Enchantments.SILK_TOUCH:Enchantments.FORTUNE),enchant==1?1:3);h.assertTrue(tool.isCorrectToolForDrops(state),"Halite retains its normal correct-tool rules");
            for(int i=0;i<128;i++){var drops=Block.getDrops(state,h.getLevel(),at,null,p,tool);h.assertTrue(drops.size()==1&&drops.getFirst().is(Minerals.HALITE),"Only halite powder; no host pebble or ore block, including Silk Touch");int count=drops.getFirst().getCount();h.assertTrue(count>=4&&count<=9,"Fortune and ordinary tools stay within the requested4..9 range");quantities.add(count);samples++;}
        }h.assertTrue(quantities.equals(Set.of(4,5,6,7,8,9)),"Every quantity in the inclusive range is reachable");dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("HALITE2850_LOOT samples={} counts={} onlyPowder=true noMatrix=true",samples,quantities);h.succeed();
    }
}
