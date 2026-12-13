package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.brewing.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.Vec3;
public final class Trader2815GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    public static WanderingTrader fixture(net.minecraft.server.level.ServerLevel w,Vec3 at){var n=FireRoaming2814GameTests.trader(w,at);((RoamingTraderAccess)n).stock().clearContent();n.getInventory().clearContent();n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_KNIFE));return n;}
    public static RoamingTraders.State state(WanderingTrader n){return ((RoamingTraderAccess)n).roaming();}
    private static WanderingTrader fixture(GameTestHelper h){return fixture(h.getLevel(),h.absoluteVec(new Vec3(2,150,2)));}
    private static List<ItemStack> all(WanderingTrader n){var owner=UUID.randomUUID();state(n).acquire(owner);var a=new ArrayList<ItemStack>();a.add(n.getMainHandItem().copy());for(var bag:List.of(state(n).stock(),n.getInventory()))for(int i=0;i<bag.getContainerSize();i++)if(!bag.getItem(i).isEmpty())a.add(bag.getItem(i).copy());state(n).release(owner);return a;}
    private static boolean same(List<ItemStack> a,List<ItemStack> b){var remaining=new ArrayList<>(b);for(var item:a){int at=-1;for(int i=0;i<remaining.size();i++)if(ItemStack.matches(item,remaining.get(i))){at=i;break;}if(at<0)return false;remaining.remove(at);}return remaining.isEmpty();}
    @GameTest public void choosesStrongestActualStackNotFirstMetalAndKeepsFullBagsExact(GameTestHelper h){
        var n=fixture(h);var s=state(n).stock();for(int i=0;i<18;i++)s.setItem(i,new ItemStack(Items.DIAMOND,64));for(int i=0;i<n.getInventory().getContainerSize();i++)n.getInventory().setItem(i,new ItemStack(Items.EMERALD,64));
        var sword=new ItemStack(MetalWeapons.ITEMS.get("iron_longsword"));sword.setDamageValue(39);sword.set(DataComponents.CUSTOM_NAME,Component.literal("Kept edge"));s.setItem(17,sword);s.setItem(0,new ItemStack(MetalWeapons.ITEMS.get("bronze_knife")));var old=n.getMainHandItem().copy();var expected=all(n);state(n).prepare();check(h,ItemStack.matches(n.getMainHandItem(),sword)&&s.getItem(17).is(old.getItem()),"Last-slot stronger sword replaces a dagger even in fully occupied bags, without resetting name or wear");check(h,same(expected,all(n)),"Every original stack is conserved exactly across the atomic full-bag swap");n.discard();h.succeed();
    }
    @GameTest public void sharpenedAttributesTiesAndUnusableItemsAreHandled(GameTestHelper h){
        var n=fixture(h);var s=state(n).stock();var sword=new ItemStack(MetalWeapons.ITEMS.get("iron_longsword"));n.setItemSlot(EquipmentSlot.MAINHAND,sword.copy());s.setItem(0,sword.copy());state(n).prepare();check(h,s.getItem(0).is(sword.getItem()),"Equal damage leaves the current hand stable");
        var sharp=Sharpening.finish(sword);sharp.setDamageValue(21);s.setItem(9,sharp);state(n).prepare();check(h,ItemStack.matches(n.getMainHandItem(),sharp)&&CombatRules.damage(sharp)==CombatRules.damage(sword)+1,"Actual per-stack sharpened damage wins and wear survives");
        n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_KNIFE));s.clearContent();var broken=new ItemStack(Items.NETHERITE_AXE);ToolWear.set(broken,ToolWear.maximum(broken));s.setItem(0,broken);s.setItem(1,new ItemStack(Items.BOW));s.setItem(2,new ItemStack(Items.IRON_CHESTPLATE));s.setItem(3,new ItemStack(dev.primitivesurvival.combat.Javelins.ITEMS.values().iterator().next()));state(n).prepare();check(h,n.getMainHandItem().is(ModItems.IRON_KNIFE),"Broken tools, bows, armor and projectile launchers never replace a usable melee weapon");n.discard();h.succeed();
    }
    @GameTest public void nativeBagAndStackedStoneWeaponsKeepCountsAndRejectNoRoom(GameTestHelper h){
        var n=fixture(h);var s=state(n).stock();n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.WOODEN_SPEAR));n.getInventory().setItem(0,new ItemStack(ModItems.OBSIDIAN_FLAKE,3));state(n).prepare();check(h,n.getMainHandItem().is(ModItems.OBSIDIAN_FLAKE)&&n.getMainHandItem().getCount()==1&&n.getInventory().getItem(0).getCount()==2&&s.countItem(Items.WOODEN_SPEAR)==1,"Native bag stacked weapons equip exactly one and stow the original");
        for(int i=0;i<18;i++)s.setItem(i,new ItemStack(Items.DIAMOND,64));for(int i=0;i<n.getInventory().getContainerSize();i++)n.getInventory().setItem(i,new ItemStack(Items.EMERALD,64));s.setItem(0,new ItemStack(ModItems.OBSIDIAN_FLAKE,3));n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.WOODEN_SPEAR));state(n).prepare();check(h,n.getMainHandItem().is(Items.WOODEN_SPEAR)&&s.getItem(0).getCount()==3,"If a stacked upgrade leaves no space for the original, selection is refused without loss");n.discard();h.succeed();
    }
    @GameTest public void tradeEscrowAndPotionUseFreezeSelectionUntilReleased(GameTestHelper h){
        var n=fixture(h);var p=Molar2812GameTests.player(h);p.setPos(n.position());var menu=new TradeMenu(7,p.getInventory(),(TradePartner)n);p.containerMenu=menu;var s=state(n).stock();s.setItem(4,new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")));state(n).prepare();check(h,n.getMainHandItem().is(ModItems.IRON_KNIFE)&&s.getItem(4).is(MetalWeapons.ITEMS.get("iron_longsword")),"Owned shop slots are not rearranged by AI or validation");menu.clicked(TradeMenu.NPC_START+4,1,ContainerInput.PICKUP,p);state(n).prepare();check(h,menu.take.getItem(0).is(MetalWeapons.ITEMS.get("iron_longsword"))&&n.getMainHandItem().is(ModItems.IRON_KNIFE),"Proposed goods stay in escrow");menu.removed(p);p.containerMenu=p.inventoryMenu;state(n).prepare();check(h,n.getMainHandItem().is(MetalWeapons.ITEMS.get("iron_longsword")),"Cancellation returns the real weapon before selection resumes");
        s.clearContent();n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_KNIFE));n.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(BrewingItems.ULTIMATE));n.startUsingItem(InteractionHand.OFF_HAND);s.setItem(8,new ItemStack(Items.IRON_AXE));state(n).prepare();check(h,n.isUsingItem()&&n.getMainHandItem().is(ModItems.IRON_KNIFE),"Native potion use retains hand and active use state");n.stopUsingItem();state(n).prepare();check(h,n.getMainHandItem().is(Items.IRON_AXE)&&n.getOffhandItem().is(BrewingItems.ULTIMATE),"Selection resumes after use without touching the dose");n.discard();h.succeed();
    }
    @GameTest public void existingSavesEmptyHandsAndDeathKeepActualSelectedWeapons(GameTestHelper h){
        var n=fixture(h);var s=state(n).stock();s.setItem(11,new ItemStack(MetalWeapons.ITEMS.get("iron_longsword")));var owner=UUID.randomUUID();state(n).acquire(owner);var copy=(WanderingTrader)Mercenary288Cases.reload(n);state(n).release(owner);state(copy).prepare();check(h,copy.getMainHandItem().is(MetalWeapons.ITEMS.get("iron_longsword")),"An already provisioned saved trader chooses the superior actual item on reload");
        s.clearContent();n.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);s.setItem(12,new ItemStack(Items.IRON_SPEAR));state(n).prepare();check(h,n.getMainHandItem().is(Items.IRON_SPEAR)&&s.getItem(12).isEmpty(),"A missing or broken hand is replenished from existing stock only");s.setItem(7,new ItemStack(Items.IRON_AXE));n.hurtServer(h.getLevel(),n.damageSources().genericKill(),10000);state(n).prepare();var body=h.getLevel().getEntitiesOfClass(CarcassEntity.class,n.getBoundingBox().inflate(5),b->n.getUUID().equals(b.source())).getFirst();check(h,body.getItem(0).is(Items.IRON_SPEAR)&&body.countItem(Items.IRON_AXE)==1&&n.getMainHandItem().isEmpty()&&s.isEmpty(),"Death transfers the original held weapon and stronger pending stock without postmortem re-equipping");n.discard();h.succeed();
    }
}
