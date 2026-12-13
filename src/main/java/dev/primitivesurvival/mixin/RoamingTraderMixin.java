package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(WanderingTrader.class)
public abstract class RoamingTraderMixin extends AbstractVillager implements RoamingTraderAccess {
    @Unique private RoamingTraders.State primitive$state;
    protected RoamingTraderMixin(EntityType<? extends AbstractVillager> type,Level level){super(type,level);}
    @Override public RoamingTraders.State roaming(){if(primitive$state==null)primitive$state=new RoamingTraders.State((WanderingTrader)(Object)this);return primitive$state;}
    @Override public SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor world,net.minecraft.world.DifficultyInstance difficulty,EntitySpawnReason reason,SpawnGroupData group){var result=super.finalizeSpawn(world,difficulty,reason,group);if(reason!=EntitySpawnReason.LOAD&&reason!=EntitySpawnReason.DIMENSION_TRAVEL&&reason!=EntitySpawnReason.CONVERSION)roaming().newSpawn(reason);return result;}
    @Inject(method="registerGoals",at=@At("TAIL")) private void primitive$goals(CallbackInfo ci){RoamingTraders.goals((WanderingTrader)(Object)this,goalSelector,targetSelector);}
    /** Match the ordinary camp walk in native destination, home and random-stroll goals. */
    @ModifyConstant(method="registerGoals",constant=@Constant(doubleValue=.35D),expect=3)
    private double primitive$tribalWalkingSpeed(double original){return .9D;}
    @Inject(method="aiStep",at=@At("HEAD")) private void primitive$prepare(CallbackInfo ci){if(!level().isClientSide()){roaming().prepare();roaming().updateThreats();}}
    @Inject(method="aiStep",at=@At("TAIL")) private void primitive$nightTorch(CallbackInfo ci){if(!level().isClientSide())roaming().nightLight.tick();}
    @Inject(method="mobInteract",at=@At("HEAD"),cancellable=true) private void primitive$trade(Player p,InteractionHand hand,CallbackInfoReturnable<InteractionResult> cir){if(p instanceof ServerPlayer player&&tradeAllowed(p)){TribeTrade.open(player,this);if(player.containerMenu instanceof TradeMenu menu&&menu.holds(this))setTradingPlayer(player);}cir.setReturnValue(InteractionResult.SUCCESS);}
    @Override public boolean hurtServer(ServerLevel world,DamageSource source,float amount){boolean hit=super.hurtServer(world,source,amount);if(hit&&isAlive())roaming().hit(source.getEntity() instanceof LivingEntity living?living:null);return hit;}
    @Override protected void dropCustomDeathLoot(ServerLevel world,DamageSource source,boolean playerKilled){roaming().drop(world);super.dropCustomDeathLoot(world,source,playerKilled);}
    @Inject(method="addAdditionalSaveData",at=@At("HEAD")) private void primitive$prepareBeforeEquipmentSave(ValueOutput out,CallbackInfo ci){roaming().prepare();}
    @Inject(method="addAdditionalSaveData",at=@At("TAIL")) private void primitive$save(ValueOutput out,CallbackInfo ci){roaming().save(out);}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL")) private void primitive$load(ValueInput in,CallbackInfo ci){roaming().load(in);}
}
