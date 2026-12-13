package dev.primitivesurvival.mounts;

import dev.primitivesurvival.ModItems;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class Mounts {
    public static Item BOLA;
    public static EntityType<BolaEntity> BOLA_TYPE;
    public static boolean supports(Entity entity){return entity.getType()==EntityTypes.HORSE||entity.getType()==EntityTypes.DONKEY||entity.getType()==EntityTypes.MULE||entity.getType()==EntityTypes.CAMEL;}
    public static boolean requiresBola(Entity entity){return entity.getType()==EntityTypes.HORSE||entity.getType()==EntityTypes.DONKEY||entity.getType()==EntityTypes.MULE;}
    public static boolean riddenWalk(AbstractHorse horse){return requiresBola(horse)&&horse.getControllingPassenger() instanceof Player rider&&!rider.isSprinting();}
    public static MountState state(AbstractHorse horse){return ((MountAccess)horse).primitive$mount();}
    public static int cargoColumns(AbstractHorse horse){return horse.getType()==EntityTypes.HORSE?3:horse.getType()==EntityTypes.DONKEY?6:5;}
    public static boolean busy(Entity entity){return entity instanceof AbstractHorse h&&supports(h)&&!h.level().isClientSide()&&state(h).busy();}
    public static void initialize(){
        BolaBindings.initialize();
        MountImpacts.initialize();
        MountRules.initialize();var id=Identifier.parse("primitive_survival:bola");
        BOLA=Registry.register(BuiltInRegistries.ITEM,id,new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(16)){
            @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
                var stack=player.getItemInHand(hand);
                if(level instanceof net.minecraft.server.level.ServerLevel world){
                    Projectile.spawnProjectileFromRotation((w,owner,s)->new BolaEntity(w,owner,s),world,stack,player,0,(float)MountRules.get().velocity(),1F);
                    player.getCooldowns().addCooldown(stack,12);stack.consume(1,player);
                }
                player.playSound(net.minecraft.sounds.SoundEvents.SNOWBALL_THROW,.7F,.8F);return InteractionResult.SUCCESS;
            }
        });
        BOLA_TYPE=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.<BolaEntity>of(BolaEntity::new,MobCategory.MISC).sized(.3F,.3F).clientTrackingRange(6).updateInterval(2).build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
        UseEntityCallback.EVENT.register((player,world,hand,entity,hit)->{
            if(dev.primitivesurvival.combat.WeaponInteractions.untiedWildHorse(entity))return dev.primitivesurvival.combat.WeaponInteractions.held(player)?InteractionResult.PASS:InteractionResult.CONSUME;
            if(entity instanceof AbstractHorse mount&&supports(mount)&&player.getItemInHand(hand).is(Items.CHEST))return InteractionResult.SUCCESS;
            if(!(entity instanceof AbstractHorse horse)||!supports(horse)||horse.isTamed()||horse.isBaby()||horse.isVehicle())return InteractionResult.PASS;
            if(horse.isFood(player.getItemInHand(hand)))return InteractionResult.PASS;
            if(world.isClientSide())return InteractionResult.SUCCESS;
            if(state(horse).captured()&&player.startRiding(horse)){state(horse).begin(player);return InteractionResult.SUCCESS;}
            horse.makeMad();return InteractionResult.SUCCESS;
        });
    }
}
