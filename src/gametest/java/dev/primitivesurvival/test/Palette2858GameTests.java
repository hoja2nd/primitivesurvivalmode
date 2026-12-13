package dev.primitivesurvival.test;
import dev.primitivesurvival.painting.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.*;
public final class Palette2858GameTests {
    @GameTest public void placedPaletteUpdatePacketKeepsNineRealSlotsAndColourComponents(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(2,140,2));h.getLevel().setBlock(pos,PaintBoxes.BLOCK.defaultBlockState(),3);var b=(PaintBoxes.Entity)h.getLevel().getBlockEntity(pos);b.setItem(0,Paints.stack(PaintColour.base(0)));b.setItem(8,Paints.stack(PaintColour.mix(java.util.List.of(PaintColour.base(0x994936),PaintColour.base(0x244ab3)))));var packet=b.getUpdatePacket();var tag=b.getUpdateTag(h.getLevel().registryAccess());var copy=new PaintBoxes.Entity(pos,b.getBlockState());copy.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));h.assertTrue(packet!=null&&ItemStack.matches(b.getItem(0),copy.getItem(0))&&copy.getItem(4).isEmpty()&&ItemStack.matches(b.getItem(8),copy.getItem(8)),Component.literal("Actual native update tag and packet preserve black, empty positions, mixture density and remaining uses"));h.succeed();
    }
    @GameTest public void largePotUsesOneHardnessAndNativeHandMiningInsteadOfInstantBreak(GameTestHelper h){
        var p=Bread2851GameTests.player(h);p.getInventory().clearContent();p.setOnGround(true);var pos=h.absolutePos(new BlockPos(2,140,2));var pot=Blocks.DECORATED_POT.defaultBlockState();h.assertTrue(pot.getDestroySpeed(h.getLevel(),pos)==1&&Math.abs(pot.getDestroyProgress(p,h.getLevel(),pos)-1/30F)<.00001&&Blocks.STONE.defaultBlockState().getDestroySpeed(h.getLevel(),pos)==1.5F,Component.literal("Only the large pot changes from instant to native30-tick barehand hardness; stone stays unchanged"));h.succeed();
    }
}
