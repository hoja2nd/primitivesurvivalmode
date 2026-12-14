package dev.primitivesurvival.carcass;
import dev.primitivesurvival.*;
import dev.primitivesurvival.crafting.ToolFunctions;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.storage.MaterialPouch;
import java.util.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.AABB;
public final class Carcasses {
    public static EntityType<CarcassEntity> TYPE;
    public static final int LIFETIME=6000,CHUNK_LIMIT=64;
    public static boolean seafood(LivingEntity animal){return !(animal instanceof net.minecraft.world.entity.animal.fish.AbstractFish)&&(animal instanceof net.minecraft.world.entity.animal.fish.WaterAnimal||animal instanceof net.minecraft.world.entity.animal.AgeableWaterCreature||animal instanceof net.minecraft.world.entity.animal.turtle.Turtle||animal instanceof net.minecraft.world.entity.animal.nautilus.AbstractNautilus);}
    public static boolean supported(LivingEntity animal){return !(animal instanceof net.minecraft.world.entity.animal.bee.Bee)&&(animal instanceof Animal||seafood(animal)||animal instanceof net.minecraft.world.entity.ambient.Bat);}
    /** Four portions per standing collision volume, bounded1..16; sitting never changes the yield. */
    public static int meatCount(LivingEntity animal){var size=animal.getDimensions(Pose.STANDING);return Math.clamp(Math.round(size.width()*size.width()*size.height()*4),1,16);}
    public static CarcassEntity create(ServerLevel world,Animal animal,net.minecraft.world.damagesource.DamageSource source){return create(world,(LivingEntity)animal,source);}
    public static CarcassEntity create(ServerLevel world,Animal animal){return create(world,(LivingEntity)animal);}
    public static CarcassEntity create(ServerLevel world,LivingEntity animal,net.minecraft.world.damagesource.DamageSource source){
        var corpse=create(world,animal);
        // Newly supported marine species keep native non-food loot, including squid ink.
        if(!animal.isBaby()&&!(animal instanceof Animal)&&seafood(animal))animal.getLootTable().ifPresent(table->animal.dropFromLootTable(world,source,animal.getLastHurtByPlayer()!=null,table,stack->{
            if(animal instanceof net.minecraft.world.entity.animal.dolphin.Dolphin&&(stack.is(Items.COD)||stack.is(Items.COOKED_COD)))return;
            var remaining=stack.copy();for(int slot=1;slot<4&&!remaining.isEmpty();slot++)if(corpse.getItem(slot).isEmpty()){corpse.setItem(slot,remaining);remaining=ItemStack.EMPTY;}
            if(!remaining.isEmpty())animal.spawnAtLocation(world,remaining);
        }));
        if(source.getEntity() instanceof net.minecraft.world.entity.animal.wolf.Wolf wolf){var brain=AnimalBrain.get(wolf);
            if(brain!=null&&brain.state()==AnimalBrain.State.HUNT&&brain.focus()==animal)corpse.setItem(0,ItemStack.EMPTY);
        }
        return corpse;
    }
    public static void initialize(){
        CarcassYields.initialize();
        var id=Identifier.parse("primitive_survival:carcass");TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.of(CarcassEntity::new,MobCategory.MISC).sized(1.4F,.4F).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
        FabricDefaultAttributeRegistry.register(TYPE,Mob.createMobAttributes().add(Attributes.MAX_HEALTH,1).add(Attributes.MOVEMENT_SPEED,0));
    }
    public static CarcassEntity create(ServerLevel world,LivingEntity animal){
        var corpse=blank(world,animal);
        corpse.appearance(animal);
        if(animal instanceof net.minecraft.world.entity.animal.sheep.Sheep sheep)corpse.sheepAppearance(sheep.getColor(),sheep.isSheared());
        fillAnimal(corpse,animal);world.addFreshEntity(corpse);return corpse;
    }
    private static CarcassEntity blank(ServerLevel world,LivingEntity animal){
        var pos=animal.blockPosition();int x=Math.floorDiv(pos.getX(),16)*16,z=Math.floorDiv(pos.getZ(),16)*16;
        var existing=world.getEntitiesOfClass(CarcassEntity.class,new AABB(x,world.getMinY(),z,x+16,world.getMaxY()+1,z+16));
        if(existing.size()>=CHUNK_LIMIT){var oldest=existing.stream().min(Comparator.comparingLong(c->c.expires)).orElseThrow();oldest.dropRemaining(world);oldest.discard();}
        var corpse=TYPE.create(world,EntitySpawnReason.CONVERSION);if(corpse==null)throw new IllegalStateException("Carcass creation failed");corpse.source(animal.getUUID());corpse.baby(animal.isBaby());
        corpse.setPos(animal.position());corpse.setYRot(animal.getYRot());corpse.species(BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).toString());corpse.expires=world.getGameTime()+LIFETIME;return corpse;
    }
    public static CarcassEntity create(ServerLevel world,dev.primitivesurvival.tribes.TribeNpc npc){
        return createHumanoid(world,npc,List.of(npc.mercenaryInventory(),npc.stock(),npc.cargo),ItemStack.EMPTY);
    }
    public static CarcassEntity create(ServerLevel world,net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader npc,net.minecraft.world.Container stock,ItemStack reserve){
        return createHumanoid(world,npc,List.of(stock,npc.getInventory()),reserve);
    }
    public static CarcassEntity createHumanoid(ServerLevel world,LivingEntity npc,List<? extends net.minecraft.world.Container> bags,ItemStack reserve){
        var corpse=blank(world,npc);corpse.appearance(npc);
        var gear=new EquipmentSlot[]{EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
        int[] cells={0,3,4,5,6,7};for(int i=0;i<gear.length;i++){corpse.setItem(cells[i],npc.getItemBySlot(gear[i]).copy());npc.setItemSlot(gear[i],ItemStack.EMPTY);}
        int next=8;for(var bag:bags)for(int i=0;i<bag.getContainerSize();i++){
            var stack=bag.removeItemNoUpdate(i);if(stack.isEmpty())continue;
            int cell=stack.is(dev.primitivesurvival.metallurgy.Minerals.GOLD_COIN)&&corpse.getItem(1).isEmpty()?1:stack.is(ModItems.ROPE)&&corpse.getItem(2).isEmpty()?2:next++;
            if(cell<corpse.getContainerSize())corpse.setItem(cell,stack);
            else npc.spawnAtLocation(world,stack);
        }
        if(!reserve.isEmpty())corpse.setItem(next,reserve.copy());
        world.addFreshEntity(corpse);return corpse;
    }

    private static void fillAnimal(CarcassEntity corpse,LivingEntity animal){
        String kind=BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).getPath();
        var profile=WildlifeConfig.get(kind);int meat=animal instanceof WildAnimal?profile.meat():4,hide=animal instanceof WildAnimal?profile.hide():2,bones=CarcassYields.bones(animal),antlers=animal instanceof WildAnimal?profile.antlers():0;
        Item food=switch(kind){case "deer"->animal.isOnFire()?ModItems.COOKED_VENISON:ModItems.VENISON;case "cow","mooshroom","aurochs"->animal.isOnFire()?Items.COOKED_BEEF:Items.BEEF;case "boar","pig","hoglin"->animal.isOnFire()?Items.COOKED_PORKCHOP:Items.PORKCHOP;case "sheep","mouflon"->animal.isOnFire()?Items.COOKED_MUTTON:Items.MUTTON;case "rabbit"->animal.isOnFire()?Items.COOKED_RABBIT:Items.RABBIT;case "chicken"->animal.isOnFire()?Items.COOKED_CHICKEN:Items.CHICKEN;default->animal.isOnFire()?ModItems.COOKED_GAME_MEAT:ModItems.GAME_MEAT;};
        Item skin=kind.equals("rabbit")?Items.RABBIT_HIDE:(kind.equals("chicken")||kind.equals("parrot"))?Items.FEATHER:Items.LEATHER;
        if(animal instanceof net.minecraft.world.entity.animal.sheep.Sheep sheep){skin=Items.WOOL.pick(sheep.getColor());hide=sheep.isSheared()?0:2;}
        if(kind.equals("mouflon"))skin=Items.WOOL.pick(DyeColor.BROWN);
        if(skin==Items.LEATHER&&!CarcassYields.leather(animal))hide=0;
        if(kind.equals("rabbit"))hide=1;
        if(kind.equals("chicken"))hide=4;
        meat=meatCount(animal);
        if(animal instanceof net.minecraft.world.entity.ambient.Bat){food=ModItems.GAME_MEAT;meat=1;hide=0;bones=0;antlers=0;}
        if(seafood(animal)){food=animal.isOnFire()?ModItems.COOKED_SEAFOOD_MEAT:ModItems.SEAFOOD_MEAT;if(!(animal instanceof Animal)){hide=0;antlers=0;}}
        // A young animal yields meat at its current size and fewer usable materials.
        if(animal.isBaby()) {
            corpse.setItem(0,new ItemStack(food,meat));
            if(hide>=2)corpse.setItem(1,new ItemStack(skin,hide/2));
            return;
        }
        if(meat>0)corpse.setItem(0,new ItemStack(food,meat));if(hide>0)corpse.setItem(1,new ItemStack(skin,hide));if(bones>0)corpse.setItem(2,new ItemStack(Items.BONE,bones));if(antlers>0)corpse.setItem(3,new ItemStack(ModItems.ANTLER,antlers));
        int fat=CarcassYields.fat(animal);if(fat>0)corpse.setItem(4,new ItemStack(ModItems.ANIMAL_FAT,fat));
        if(kind.equals("horse"))corpse.setItem(5,new ItemStack(ModItems.HORSEHAIR,2));
        if(kind.equals("aurochs"))corpse.setItem(3,new ItemStack(dev.primitivesurvival.combat.Archery.HORN,2));
        if(kind.equals("mouflon"))corpse.setItem(3,new ItemStack(ModItems.MOUFLON_HORN,2));
        var trophy = dev.primitivesurvival.equipment.TrophyFurs.forCarcass(animal);
        if (!trophy.isEmpty()) corpse.setItem(dev.primitivesurvival.equipment.TrophyFurs.CARCASS_SLOT, trophy);
    }
    public static ItemStack knife(Player player){
        if(valid(player.getMainHandItem()))return player.getMainHandItem();
        for(int i=0;i<player.getInventory().getContainerSize();i++)if(valid(player.getInventory().getItem(i)))return player.getInventory().getItem(i);
        if(player instanceof ServerPlayer p)for(var item:MaterialPouch.get(p).items)if(valid(item))return item;
        return ItemStack.EMPTY;
    }
    private static boolean valid(ItemStack s){return !s.isEmpty()&&(ToolFunctions.of(s).contains("knife")||s.is(FLAKES))&&ToolWear.damage(s)<ToolWear.maximum(s);}
    public static void wearKnife(ServerPlayer p){
        var knife=knife(p);if(knife.isEmpty())throw new IllegalStateException("Extraction without a usable cutting tool");
        if(ToolWear.stone(knife)){if(!p.hasInfiniteMaterials()){int wear=ToolWear.damage(knife)+1;if(wear>=ToolWear.maximum(knife)){knife.shrink(1);ToolWear.set(knife,0);}else ToolWear.set(knife,wear);}}else knife.hurtAndBreak(1,p.level(),p,ignored->{});p.getInventory().setChanged();MaterialPouch.get(p).setChanged();
    }
    private static final net.minecraft.tags.TagKey<Item> FLAKES=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,Identifier.parse("primitive_survival:flakes"));
}
