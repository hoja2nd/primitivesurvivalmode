package dev.primitivesurvival.world;
import dev.primitivesurvival.crafting.ToolFunctions;
import dev.primitivesurvival.ToolWear;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
/** Complete the four mod species not covered by the native axe transformer or willow bark state. */
public final class WoodStripping {
    public static final Map<Block,Block> STRIPPED=new LinkedHashMap<>();
    public static void registerUse(){UseBlockCallback.EVENT.register(WoodStripping::strip);}
    public static void initialize(){
        for(String wood:List.of("pine","coca","tea","yew")){
            var raw=BuiltInRegistries.BLOCK.getValue(Identifier.parse("primitive_survival:"+wood+"_log"));var id=Identifier.parse("primitive_survival:stripped_"+wood+"_log");
            var b=Registry.register(BuiltInRegistries.BLOCK,id,new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(raw).setId(ResourceKey.create(Registries.BLOCK,id))));
            Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(b,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix().component(net.minecraft.core.component.DataComponents.COOKING_FUEL,new net.minecraft.world.item.component.CookingFuel(new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(300),new net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.Constant(1)))));
            STRIPPED.put(raw,b);
        }
    }
    public static InteractionResult strip(Player p,Level w,InteractionHand hand,BlockHitResult hit){
        var at=hit.getBlockPos();var state=w.getBlockState(at);var target=STRIPPED.get(state.getBlock());var axe=p.getItemInHand(hand);
        if(target==null||state.getValue(RotatedPillarBlock.AXIS)!=Direction.Axis.Y||axe.isEmpty()||!ToolFunctions.of(axe).contains("axe")||ToolWear.maximum(axe)>0&&ToolWear.damage(axe)>=ToolWear.maximum(axe))return InteractionResult.PASS;
        if(!w.mayInteract(p,at)||!p.mayUseItemAt(at,hit.getDirection(),axe))return InteractionResult.FAIL;
        // Harvest consumes this interaction on both sides; stripping requires a later click.
        if(state.is(Pines.LOG)&&state.getValue(Pines.PineLog.RESIN_LEVEL)==3)return state.useItemOn(axe,w,p,hand,hit);
        if(p instanceof ServerPlayer server){w.setBlock(at,target.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Y),3);axe.hurtAndBreak(1,server,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);w.playSound(null,at,SoundEvents.AXE_STRIP.value(),SoundSource.BLOCKS,1,1);p.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(axe.getItem()));}
        return InteractionResult.SUCCESS;
    }
}
