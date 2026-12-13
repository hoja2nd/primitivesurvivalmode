package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.storage.MaterialPouch;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
public final class Mercenary288GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2,3,2)));return p;}
    private static TribeNpc npc(GameTestHelper h,ServerPlayer p,boolean barbarian){return Mercenary288Cases.npc(h.getLevel(),barbarian,p.getX()+1,p.getY(),p.getZ());}
    private static int coins(ServerPlayer p){int n=0;for(var c:List.of(p.getInventory(),MaterialPouch.get(p)))for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(Minerals.GOLD_COIN))n+=c.getItem(i).getCount();return n;}
    @GameTest public void actualHumanAndBarbarianDeathsKeepEveryPossessionAndArmorWithoutLooseDrops(GameTestHelper h){
        var p=player(h);for(boolean barbarian:List.of(false,true)){var n=npc(h,p,barbarian);var weapon=new ItemStack(ModItems.OBSIDIAN_AXE);weapon.setDamageValue(9);weapon.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("actual weapon"));n.setItemSlot(EquipmentSlot.MAINHAND,weapon);n.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(ModItems.STONE_KNIFE));n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));
            for(int i=0;i<18;i++)n.stock().setItem(i,new ItemStack(Items.FLINT,i+1));for(int i=0;i<8;i++)n.cargo.setItem(i,new ItemStack(Items.FEATHER,i+1));int drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,n.getBoundingBox().inflate(4)).size();var b=Mercenary288Cases.kill(n);
            check(h,b.getContainerSize()==36&&ItemStack.matches(b.getItem(0),weapon)&&b.getItem(3).is(ModItems.STONE_KNIFE)&&b.getItem(4).is(Items.IRON_HELMET)&&b.getItem(5).is(Items.IRON_CHESTPLATE),"Actual death transfers exact worn equipment and components");int flint=0,feathers=0;for(int i=0;i<36;i++){if(b.getItem(i).is(Items.FLINT))flint+=b.getItem(i).getCount();if(b.getItem(i).is(Items.FEATHER))feathers+=b.getItem(i).getCount();}check(h,flint==171&&feathers==36&&h.getLevel().getEntitiesOfClass(ItemEntity.class,n.getBoundingBox().inflate(4)).size()==drops,"All eighteen stock and eight cargo cells move once, without loose death drops");var copy=Mercenary288Cases.reload(b);check(h,ItemStack.matches(copy.getItem(0),weapon)&&copy.getItem(4).is(Items.IRON_HELMET)&&copy.getContainerSize()==36,"Native save preserves 36-slot corpse inventory and armor");b.discard();}h.succeed();
    }
    @GameTest public void bareHandsLootEachArmorPieceAndWeaponIndependentlyAndRejectInsertion(GameTestHelper h){
        var p=player(h);var n=npc(h,p,false);n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.IRON_CHESTPLATE));var b=Mercenary288Cases.kill(n);p.setPos(b.position());b.interact(p,InteractionHand.MAIN_HAND,net.minecraft.world.phys.Vec3.ZERO);check(h,p.containerMenu instanceof CorpseInventoryMenu,"Actual bare-hand interaction opens belongings, not animal butchering");var menu=(CorpseInventoryMenu)p.containerMenu;menu.clicked(4,0,ContainerInput.PICKUP,p);check(h,menu.getCarried().is(Items.IRON_HELMET)&&b.getItemBySlot(EquipmentSlot.HEAD).isEmpty()&&b.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),"Taking helmet removes only helmet from native equipment");menu.setCarried(ItemStack.EMPTY);menu.quickMoveStack(p,5);check(h,b.getItemBySlot(EquipmentSlot.CHEST).isEmpty()&&!b.getItem(0).isEmpty(),"Shift-taken chest leaves weapon intact");menu.setCarried(new ItemStack(Items.DIAMOND));menu.clicked(4,0,ContainerInput.PICKUP,p);check(h,b.getItem(4).isEmpty()&&menu.getCarried().is(Items.DIAMOND),"Cannot insert or swap player possessions into corpse");menu.setCarried(ItemStack.EMPTY);var second=player(h);second.setPos(b.position());var view=new CorpseInventoryMenu(7,second.getInventory(),b);second.containerMenu=view;menu.clicked(0,0,ContainerInput.PICKUP,p);view.clicked(0,0,ContainerInput.PICKUP,second);check(h,menu.getCarried().is(ModItems.STONE_SPEAR)&&view.getCarried().isEmpty()&&((TribeNpc)b.clientVisual()).getMainHandItem().isEmpty(),"Two viewers cannot duplicate the weapon; actual visual hand clears");menu.setCarried(ItemStack.EMPTY);p.setPos(b.position().add(20,0,0));check(h,!menu.stillValid(p),"Distance invalidates stale corpse access");b.discard();h.succeed();
    }
    @GameTest public void recruitmentUsesExistingMetalValuesWearAndEtchingAndOnlyRealCoins(GameTestHelper h){
        var p=player(h);var n=npc(h,p,false);check(h,Mercenaries.price(n).total()==50,"Stone-equipped baseline is50");n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.OBSIDIAN_SPEAR));check(h,Mercenaries.price(n).total()==75,"Obsidian supplement25");var sword=new ItemStack(dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("iron_longsword"));sword.setDamageValue(100);n.setItemSlot(EquipmentSlot.MAINHAND,sword);n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));var plate=MeteoricFinish.finish(new ItemStack(MeteoricIron.ITEMS.get("meteoric_iron_chestplate")));n.setItemSlot(EquipmentSlot.CHEST,plate);int cost=50+(int)Math.ceil(12*(1-100D/sword.getMaxDamage())+CampMarket.baseValue(new ItemStack(Items.IRON_HELMET))+CampMarket.baseValue(plate));check(h,Mercenaries.price(n).total()==cost,"Metal price is existing valuation times native remaining wear, includes etched value and rounds sum once");p.getInventory().setItem(0,new ItemStack(Minerals.COUNTERFEIT_GOLD_COIN,64));check(h,Mercenaries.hire(p,n).equals("funds")&&!n.hired()&&p.getInventory().getItem(0).getCount()==64,"Counterfeit coins never fund recruitment");for(int i=0;i<30;i++)MaterialPouch.get(p).setItem(i,new ItemStack(Minerals.GOLD_COIN,64));int before=coins(p);check(h,Mercenaries.hire(p,n).equals("hired")&&coins(p)==before-cost&&p.getUUID().equals(n.employer()),"Exact displayed cost is atomically charged from genuine pouch gold");check(h,Mercenaries.hire(p,n).equals("unavailable")&&coins(p)==before-cost,"Repeated hire cannot charge again");Mercenaries.dismiss(n);n.discard();h.succeed();
    }
    @GameTest public void persistentThreeMemberLimitAndCommandsRejectOtherPlayersAndStalePackets(GameTestHelper h){
        var legacy = new net.minecraft.nbt.CompoundTag();
        var previousNpc = UUID.randomUUID();
        var previousOwner = UUID.randomUUID();
        legacy.putString(previousNpc.toString(), previousOwner.toString());
        var oldRoster = MercenaryRoster.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, legacy).getOrThrow();
        check(h,oldRoster.count(previousOwner)==1 && !oldRoster.claim(previousNpc,UUID.randomUUID()),
            "The original UUID-to-owner save still preserves ownership and counts toward the cap");
        var p=player(h);var other=player(h);for(int i=0;i<4;i++)p.getInventory().setItem(i,new ItemStack(Minerals.GOLD_COIN,64));var hired=new ArrayList<TribeNpc>();for(int i=0;i<3;i++){var n=npc(h,p,false);check(h,Mercenaries.hire(p,n).equals("hired"),"First three hires accepted");hired.add(n);}var fourth=npc(h,p,false);int before=coins(p);check(h,Mercenaries.hire(p,fourth).equals("full")&&coins(p)==before,"Fourth is rejected before any charge");var roster=MercenaryRoster.get(h.getLevel());var encoded=MercenaryRoster.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,roster).getOrThrow();check(h,MercenaryRoster.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,encoded).getOrThrow().count(p.getUUID())==3,"Saved global roster counts unloaded members");var n=hired.getFirst();var menu=new MercenaryMenu(6,p.getInventory(),n);p.containerMenu=menu;check(h,menu.clickMenuButton(p,2)&&n.commandMode()==1,"Owner can select defensive order");other.containerMenu=menu;check(h,!menu.clickMenuButton(other,1)&&n.commandMode()==1,"Non-owner cannot change command with forged packet");var copy=Mercenary288Cases.reload(n);check(h,copy.employer().equals(p.getUUID())&&copy.commandMode()==1,"Owner and command survive native entity codec");p.containerMenu=p.inventoryMenu;check(h,!menu.clickMenuButton(p,1),"Closed menu rejects delayed action");Mercenary288Cases.kill(n);check(h,roster.count(p.getUUID())==2&&Mercenaries.hire(p,fourth).equals("hired"),"Actual death frees one persistent slot");for(var m:hired){Mercenaries.dismiss(m);m.discard();}Mercenaries.dismiss(fourth);fourth.discard();h.succeed();
    }
    @GameTest public void humanPickMarginCoversHeadAndArmsWithoutChangingMovementClearance(GameTestHelper h){
        var p=player(h);var n=npc(h,p,false);var b=n.getBoundingBox();var pick=b.inflate(n.getPickRadius());check(h,Math.abs(n.getBbWidth()-.6)<.0001&&Math.abs(n.getBbHeight()-1.8)<.0001&&n.getPickRadius()==.2F,"Human movement dimensions stay exact with .2 Native pick margin");check(h,pick.contains(n.getX()+.47,n.getY()+1.1,n.getZ())&&pick.contains(n.getX(),n.getY()+1.95,n.getZ()),"Visible head and idle arm edges fall inside Native pick box");var a=npc(h,p,true);check(h,a.getPickRadius()==.24F,"Barbarian visible arms use .24 pick margin with unchanged movement box");n.discard();a.discard();h.succeed();
    }
    @GameTest public void revisedAxesKeepMiningSpeedWearSharpeningAndSavedComponents(GameTestHelper h){
        for(var pair:List.of(new Item[]{ModItems.STONE_AXE},new Item[]{dev.primitivesurvival.combat.MetalWeapons.ITEMS.get("bronze_axe")})){
            var item=pair[0];boolean stone=item==ModItems.STONE_AXE;var stack=new ItemStack(item);check(h,CombatRules.damage(stack)==(stone?7:8),"Exact requested axe damage");var old=stack.copy();old.setDamageValue(17);old.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("preserved axe"));var original=old.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);old.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,original.withModifierAdded(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,stone?7:5,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND));CombatRules.updateLegacyWeapon(old);check(h,CombatRules.damage(old)==(stone?7:8)&&old.getDamageValue()==17&&old.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME).getString().equals("preserved axe"),"Known old axe modifier migrates while retaining wear and custom name");check(h,old.getMaxDamage()==stack.getMaxDamage()&&old.get(net.minecraft.core.component.DataComponents.TOOL).equals(stack.get(net.minecraft.core.component.DataComponents.TOOL)),"Native mining and durability components stay exact");if(!stone)check(h,CombatRules.damage(dev.primitivesurvival.combat.Sharpening.finish(old))==9,"Existing bronze sharpening still adds exactly one");
        }h.succeed();
    }
    @GameTest public void strictOrderDoesNotRetaliateButDefenseAllowsOnlyThreatAndNeverOwner(GameTestHelper h){
        var p=player(h);var n=npc(h,p,false);p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,64));Mercenaries.hire(p,n);var a=npc(h,p,true);n.targetedBy(a);check(h,n.getTarget()==null,"Attack-only order ignores merely targeting attacker");n.hurtServer(h.getLevel(),n.damageSources().mobAttack(a),1);check(h,n.getTarget()==null,"Attack-only does not independently retaliate when hurt");n.commandMode(1);n.targetedBy(a);check(h,n.getTarget()==a,"Defense accepts attacker targeting this follower");n.setTarget(p);check(h,n.getTarget()==a&&!n.validTarget(p),"Owner can never become a target, even after damage");var innocent=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);n.setTarget(innocent);check(h,n.getTarget()==a,"Unapproved target cannot bypass command permissions");Mercenaries.dismiss(n);n.discard();a.discard();h.succeed();
    }
    @GameTest public void sameCampDefendersCanFightTheirHiredFormerAlly(GameTestHelper h) {
        var p = player(h);
        var recruit = npc(h,p,false);
        var witness = Mercenary288Cases.campmate(recruit,p.getX()+2,p.getY(),p.getZ());
        var victim = Mercenary288Cases.campmate(recruit,p.getX()+3,p.getY(),p.getZ());
        check(h,!victim.validTarget(recruit),"Ordinary same-camp villagers stay friendly");
        p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,64));
        check(h,Mercenaries.hire(p,recruit).equals("hired"),"The original tribe member is recruited normally");
        check(h,witness.getTarget()==null && victim.getTarget()==null,"Hiring alone does not provoke an attack");
        victim.hurtServer(h.getLevel(),victim.damageSources().mobAttack(recruit),1);
        check(h,victim.getTarget()==recruit && witness.getTarget()==recruit && witness.canAttack(recruit),
            "The attacked villager and its same-camp neighbors can retaliate");
        Mercenaries.dismiss(recruit);
        check(h,!victim.validTarget(recruit),"Dismissal restores the same-camp friendly check");
        recruit.discard();
        witness.discard();
        victim.discard();
        h.succeed();
    }

    @GameTest public void hiredInventoryUsesDpsReachAndArmorAndKeepsReplacedGear(GameTestHelper h) {
        var p = player(h);
        var npc = npc(h,p,false);
        p.getInventory().setItem(0,new ItemStack(Minerals.GOLD_COIN,64));
        check(h,Mercenaries.hire(p,npc).equals("hired"),"Equipment menu is available after hire");
        var menu = new MercenaryMenu(7,p.getInventory(),npc);
        p.containerMenu=menu;
        var slow = new ItemStack(ModItems.STONE_AXE);
        slow.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,CombatRules.attributes(12,.8F));
        npc.setItemSlot(EquipmentSlot.MAINHAND,slow);
        var faster = new ItemStack(ModItems.IRON_KNIFE);
        faster.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,CombatRules.attributes(7,2));
        var spear = new ItemStack(Items.IRON_SPEAR);
        spear.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,CombatRules.attributes(7,2));
        var pack = npc.mercenaryInventory();
        pack.setItem(0,faster);
        var nonOwner = player(h);
        menu.clicked(6,0,ContainerInput.PICKUP,nonOwner);
        check(h,pack.getItem(0).is(ModItems.IRON_KNIFE) && menu.getCarried().isEmpty(),"An unrelated player cannot take the mercenary's items");
        menu.clicked(-999,0,ContainerInput.PICKUP,p);
        check(h,npc.getMainHandItem().is(ModItems.IRON_KNIFE) && npc.mercenaryInventory().countItem(ModItems.STONE_AXE)==1,
            "Higher sustained DPS beats higher damage per hit and stores the replaced weapon");
        pack.setItem(1,spear);
        menu.clicked(-999,0,ContainerInput.PICKUP,p);
        check(h,npc.getMainHandItem().is(Items.IRON_SPEAR) && npc.mercenaryInventory().countItem(ModItems.IRON_KNIFE)==1,
            "The longer weapon wins at equal DPS");
        pack.setItem(2,new ItemStack(Items.IRON_LEGGINGS));
        pack.setItem(3,new ItemStack(dev.primitivesurvival.combat.Archery.HORN_BOW));
        pack.setItem(4,new ItemStack(dev.primitivesurvival.combat.Archery.ARROW,3));
        menu.clicked(-999,0,ContainerInput.PICKUP,p);
        check(h,npc.getItemBySlot(EquipmentSlot.LEGS).is(Items.IRON_LEGGINGS),"Armor fits the correct native slot");
        var cow = EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);
        cow.setPos(npc.getX()+14,npc.getY(),npc.getZ());
        npc.commandMode(1);
        npc.targetedBy(cow);
        menu.clicked(-999,0,ContainerInput.PICKUP,p);
        check(h,npc.ranged() && npc.getMainHandItem().is(dev.primitivesurvival.combat.Archery.HORN_BOW),"At long reach the mercenary chooses its supplied bow with ammunition");
        cow.setPos(npc.getX()+1,npc.getY(),npc.getZ());
        menu.clicked(-999,0,ContainerInput.PICKUP,p);
        check(h,!npc.ranged() && npc.getMainHandItem().is(Items.IRON_SPEAR),"At close range the melee weapon's DPS takes precedence");
        pack.setItem(9,new ItemStack(Items.FEATHER));
        pack.setItem(10,new ItemStack(Items.FLINT,2));
        pack.setItem(11,new ItemStack(Items.BRICK,3));
        var copy = Mercenary288Cases.reload(npc);
        check(h,copy.mercenaryInventory().countItem(dev.primitivesurvival.combat.Archery.ARROW)==3
            && copy.getItemBySlot(EquipmentSlot.LEGS).is(Items.IRON_LEGGINGS),"Supplied armor and the pack survive the native save codec");
        var legacySave = Mercenary288Cases.save(npc);
        legacySave.getListOrEmpty("PrimitiveMercenaryInventory").subList(9,12).clear();
        var legacyPack = Mercenary288Cases.reload(npc,legacySave).mercenaryInventory();
        for (int i=0;i<12;i++) {
            check(h,ItemStack.matches(pack.getItem(i),copy.mercenaryInventory().getItem(i)),"Every expanded slot survives a save");
            check(h,ItemStack.matches(legacyPack.getItem(i),i<9 ? pack.getItem(i) : ItemStack.EMPTY),
                "An older nine-slot save keeps the original contents and leaves the three new slots empty");
        }
        menu.clicked(4,0,ContainerInput.PICKUP,p);
        check(h,menu.getCarried().is(Items.IRON_LEGGINGS) && npc.getItemBySlot(EquipmentSlot.LEGS).isEmpty(),
            "The owner can pick up equipped armor with the cursor");
        p.containerMenu=p.inventoryMenu;
        Mercenaries.dismiss(npc);
        npc.discard();
        h.succeed();
    }
}
