package dev.primitivesurvival.test;
import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.equipment.PlateArmor;
import dev.primitivesurvival.metallurgy.*;
import dev.primitivesurvival.mounts.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

public final class Weapons289GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.setPos(h.absoluteVec(new Vec3(2,50,2)));return p;}
    private static TribeNpc npc(GameTestHelper h,ServerPlayer p,boolean barbarian){return Mercenary288Cases.npc(h.getLevel(),barbarian,p.getX(),p.getY(),p.getZ()+2);}
    private static Projectile projectile(GameTestHelper h,ServerPlayer p,int type){return switch(type){case 0->new Archery.StoneArrow(h.getLevel(),p,new ItemStack(Archery.ARROW),new ItemStack(Archery.LONGBOW));case 1->new JavelinEntity(h.getLevel(),p,new ItemStack(ModItems.STONE_SPEAR));default->new BolaEntity(h.getLevel(),p,new ItemStack(Mounts.BOLA));};}
    @GameTest public void bothHandsPrioritizeEveryUseWeaponBeforeAllTribalInteractions(GameTestHelper h){
        var p=player(h);for(boolean barbarian:List.of(false,true)){var n=npc(h,p,barbarian);for(var hand:InteractionHand.values())for(var item:List.of(Archery.LONGBOW,Archery.HORN_BOW,Javelins.ITEMS.get("stone"),Mounts.BOLA,Items.CROSSBOW,Items.TRIDENT,ModItems.STONE_SPEAR)){
            p.getInventory().clearContent();p.setItemInHand(hand,new ItemStack(item));check(h,n.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO)==InteractionResult.PASS&&n.interact(p,InteractionHand.OFF_HAND,Vec3.ZERO)==InteractionResult.PASS&&p.containerMenu==p.inventoryMenu,"A weapon in either hand blocks both NPC hand interactions, even without ammunition: "+item);
        }if(!barbarian){p.getInventory().clearContent();n.employ(p.getUUID(),0);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Archery.LONGBOW));check(h,n.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO)==InteractionResult.PASS&&p.containerMenu==p.inventoryMenu,"Owned command menu also yields to bow");n.employ(null,0);p.getInventory().clearContent();n.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);check(h,p.containerMenu instanceof TradeMenu,"Bare-hand interaction still opens ordinary trade");p.closeContainer();}n.discard();}h.succeed();
    }
    @GameTest public void nativeProjectileQueriesHitVisibleArmsHeadsAndDoNotStackMargins(GameTestHelper h){
        var p=player(h);for(boolean barbarian:List.of(false,true)){var n=npc(h,p,barbarian);double edge=barbarian?.6:.47,high=barbarian?1.6:1.95;for(int type=0;type<3;type++){var shot=projectile(h,p,type);
            for(var offset:List.of(new Vec3(edge,1.1,0),new Vec3(0,high,0))){var from=n.position().add(offset).add(0,0,-2);var to=from.add(0,0,4);var area=new AABB(from,to).inflate(1);var single=ProjectileUtil.getEntityHitResult(h.getLevel(),shot,from,to,area,e->e==n,0);var many=ProjectileUtil.getManyEntityHitResult(h.getLevel(),shot,from,to,area,e->e==n,0,ClipContext.Block.COLLIDER,false,false);check(h,single!=null&&single.getEntity()==n&&many.size()==1,"Near-range single and arrow collection use visible silhouette, including zero native margin");}
            var from=n.position().add(n.getBbWidth()/2+.31,1.1,-2);var to=from.add(0,0,4);check(h,ProjectileUtil.getManyEntityHitResult(h.getLevel(),shot,from,to,new AABB(from,to).inflate(1),e->e==n,.3F,ClipContext.Block.COLLIDER,false,false).isEmpty(),"Native .3 and visual margin never add together");shot.discard();
        }n.discard();}var cow=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);cow.setPos(p.position().add(0,0,2));h.getLevel().addFreshEntity(cow);var shot=projectile(h,p,0);var from=cow.position().add(cow.getBbWidth()/2+.05,1,-2);check(h,ProjectileUtil.getEntityHitResult(h.getLevel(),shot,from,from.add(0,0,4),new AABB(from,from.add(0,0,4)).inflate(1),e->e==cow,0)==null,"Non-NPC target box remains native");cow.discard();h.succeed();
    }
    @GameTest public void actualArrowsJavelinsAndBolasHitNearArmEdgesAndStillStopAtWalls(GameTestHelper h){
        var p=player(h);for(boolean barbarian:List.of(false,true))for(int type=0;type<3;type++)for(boolean wall:List.of(false,true)){
            var n=npc(h,p,barbarian);double edge=barbarian?.6:.47;var start=n.position().add(edge,1.1,-2);var block=BlockPos.containing(n.position().add(edge,1.1,-1));h.getLevel().setBlock(block,(wall?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);var shot=projectile(h,p,type);shot.setPos(start);shot.setNoGravity(true);shot.setDeltaMovement(0,0,4);h.getLevel().addFreshEntity(shot);float health=n.getHealth();shot.tick();check(h,wall?n.getHealth()==health:n.getHealth()<health,"Actual native projectile tick "+type+" respects edge hit and wall-before-target: "+wall);h.getLevel().setBlock(block,Blocks.AIR.defaultBlockState(),2);shot.discard();n.discard();
        }h.succeed();
    }
    @GameTest public void everyMetalArmorAndWeaponUsesActualFragmentContentAndRetainsSpecialWeapon(GameTestHelper h){
        var p=player(h);var n=npc(h,p,false);var heads=List.of(Items.IRON_HELMET,PlateArmor.ITEMS.get("bronze_helmet"),PlateArmor.ITEMS.get("brass_helmet"),Items.GOLDEN_HELMET,MeteoricIron.ITEMS.get("meteoric_iron_helmet"));var chests=List.of(Items.IRON_CHESTPLATE,PlateArmor.ITEMS.get("bronze_chestplate"),PlateArmor.ITEMS.get("brass_chestplate"),Items.GOLDEN_CHESTPLATE,MeteoricIron.ITEMS.get("meteoric_iron_chestplate"));double[] head={10,5,3.75,11.25,500},chest={16,8,6,18,800};
        for(int i=0;i<5;i++){n.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_KNIFE));n.setItemSlot(EquipmentSlot.HEAD,new ItemStack(heads.get(i)));n.setItemSlot(EquipmentSlot.CHEST,new ItemStack(chests.get(i)));check(h,Math.abs(MetalEquipmentValue.value(n.getItemBySlot(EquipmentSlot.HEAD))-head[i])<1e-9&&Math.abs(MetalEquipmentValue.value(n.getItemBySlot(EquipmentSlot.CHEST))-chest[i])<1e-9,"Every metal armor is fragment unit price times actual recipe content");check(h,Mercenaries.price(n).total()==50+(int)Math.ceil(4+head[i]+chest[i]-1e-9),"All five armor materials contribute to displayed hire cost");}
        for(var e:Map.of(ModItems.IRON_KNIFE,4D,MetalWeapons.ITEMS.get("iron_longsword"),12D,MetalWeapons.ITEMS.get("bronze_longsword"),12D,MetalWeapons.ITEMS.get("bronze_knife"),8D,MeteoricIron.ITEMS.get("meteoric_iron_knife"),100D).entrySet()){var item=new ItemStack(e.getKey());check(h,MetalEquipmentValue.value(item)==e.getValue(),"Weapon metal is recipe content, not legacy finished-item valuation");n.setItemSlot(EquipmentSlot.MAINHAND,item);TribeLoadouts.enforce(n);check(h,n.getMainHandItem().is(item.getItem()),"Native armor invariant retains every genuine metal weapon, including meteorite");}
        var etched=MeteoricFinish.finish(new ItemStack(MeteoricIron.ITEMS.get("meteoric_iron_helmet")));etched.setDamageValue(17);check(h,Math.abs(MetalEquipmentValue.value(etched)-550*(1-17D/etched.getMaxDamage()))<1e-9,"Etching value and actual remaining durability still apply once");n.discard();h.succeed();
    }
    @GameTest public void unboundWildHorseDoesNothingAndRejectsDirectRideUntilCaptured(GameTestHelper h){
        var p=player(h);var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(p.position().add(0,0,2));horse.setNoAi(true);h.getLevel().addFreshEntity(horse);var state=Mounts.state(horse);horse.setHealth(horse.getMaxHealth()-2);float health=horse.getHealth();int temper=horse.getTemper();
        for(var item:List.of(Items.AIR,Items.APPLE,Items.WHEAT,Items.LEAD)){p.setItemInHand(InteractionHand.MAIN_HAND,item==Items.AIR?ItemStack.EMPTY:new ItemStack(item,3));horse.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO);check(h,!horse.isVehicle()&&!horse.isStanding()&&!horse.isEating()&&horse.getHealth()==health&&horse.getTemper()==temper&&(item==Items.AIR||p.getMainHandItem().getCount()==3),"No boarding, feeding, anger, leash or item consumption without bola");}
        check(h,!p.startRiding(horse)&&!p.startRiding(horse,true,true),"Direct and forced ride cannot bypass untied wild horse restriction");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Mounts.BOLA));check(h,horse.interact(p,InteractionHand.MAIN_HAND,Vec3.ZERO)==InteractionResult.PASS,"Bola item use remains available while aiming at wild horse");check(h,state.capture(new ItemStack(Mounts.BOLA))&&p.startRiding(horse),"A genuinely bound horse accepts boarding");state.begin(p);check(h,state.riding()&&!state.captured(),"Valid boarding enters normal bucking after releasing bola");p.stopRiding();state.tick();check(h,!p.startRiding(horse),"Dismounted wild horse must be bound again");horse.tameWithName(p);check(h,p.startRiding(horse),"Tamed horse remains freely rideable");p.stopRiding();horse.discard();h.succeed();
    }
}
