package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import dev.primitivesurvival.equipment.ArmShield;
import dev.primitivesurvival.fire.Lanterns;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class ShieldGreekGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void nativeMainHandLanternPlacementPreservesTheSingleOffhandShield(GameTestHelper h){
        var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);var floor=h.absolutePos(new BlockPos(1,2,1));h.getLevel().setBlock(floor,Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(floor.above(),Blocks.AIR.defaultBlockState(),3);p.setPos(Vec3.atCenterOf(floor.offset(2,1,0)));long now=dev.primitivesurvival.fire.LightingClock.now();var lamp=Lanterns.ignite(Lanterns.refill(new ItemStack(Lanterns.ITEM),now),now);p.setItemInHand(InteractionHand.MAIN_HAND,lamp.copy());ArmShield.set(p,new ItemStack(ModItems.PRIMITIVE_SHIELD));
        var hit=new BlockHitResult(Vec3.atCenterOf(floor),Direction.UP,floor,false);var context=new UseOnContext(p,InteractionHand.MAIN_HAND,hit);
        p.getMainHandItem().useOn(context);check(h,h.getLevel().getBlockState(floor.above()).is(Lanterns.BLOCK)&&p.getMainHandItem().isEmpty(),"Native main hand places the lantern while the offhand holds a shield");check(h,p.getOffhandItem().is(ModItems.PRIMITIVE_SHIELD),"The real offhand shield is preserved");h.succeed();
    }
    @GameTest public void greekNativeUpperArmorKeepsStatisticsAndDoesNotReplaceBootsOrLeggings(GameTestHelper h){
        for(String m:new String[]{"iron","gold"})for(String k:new String[]{"helmet","chestplate"}){
            var stack=RecipeCatalog.item("minecraft:"+(m.equals("gold")?"golden":m)+"_"+k).getDefaultInstance();var slot=k.equals("helmet")?EquipmentSlot.HEAD:EquipmentSlot.CHEST;
            check(h,stack.get(DataComponents.EQUIPPABLE).assetId().orElseThrow().identifier().toString().equals("primitive_survival:greek_"+m),"Native upper item uses Greek visual asset only");
            check(h,stack.getMaxDamage()==(m.equals("iron")?15:7)*(k.equals("helmet")?11:16),"Native armor durability remains unchanged");double defense=stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ARMOR,0,slot);check(h,defense==(m.equals("iron")?(k.equals("helmet")?4:14):(k.equals("helmet")?1:3)),"Requested native upper armor defense");
        }
        check(h,Items.IRON_BOOTS.getDefaultInstance().get(DataComponents.EQUIPPABLE).assetId().orElseThrow().identifier().toString().equals("minecraft:iron")&&Items.GOLDEN_LEGGINGS.getDefaultInstance().get(DataComponents.EQUIPPABLE).assetId().orElseThrow().identifier().toString().equals("minecraft:gold"),"Native boots and leggings retain their original equipment assets");h.succeed();
    }
}
