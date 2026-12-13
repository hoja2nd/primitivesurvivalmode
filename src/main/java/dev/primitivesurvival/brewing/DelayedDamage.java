package dev.primitivesurvival.brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/** Debt contains FINAL health damage, after shield, armor, resistance and absorption. */
public final class DelayedDamage {
    public record Debt(long due,float amount){
        public static final Codec<Debt> CODEC=RecordCodecBuilder.create(i->i.group(Codec.LONG.fieldOf("due").forGetter(Debt::due),
            Codec.floatRange(0,Float.MAX_VALUE).fieldOf("amount").forGetter(Debt::amount)).apply(i,Debt::new));
    }
    public static final AttachmentType<List<Debt>> DEBTS=AttachmentRegistry.create(Identifier.parse("primitive_survival:damage_debts"),
        b->b.initializer(List::of).persistent(Debt.CODEC.listOf()).syncWith(ByteBufCodecs.fromCodec(Debt.CODEC.listOf()),AttachmentSyncPredicate.targetOnly()));
    public static final ResourceKey<DamageType> TYPE=ResourceKey.create(Registries.DAMAGE_TYPE,Identifier.parse("primitive_survival:delayed_damage"));
    public static float pending(LivingEntity entity){var debts=entity.getAttached(DEBTS);if(debts==null)return 0;float amount=0;for(var debt:debts)amount+=debt.amount();return amount;}
    public static DamageSource source(LivingEntity entity){return new DamageSource(entity.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TYPE));}
    public static float healthAfterHit(LivingEntity entity,float target){
        float amount=entity.getHealth()-target;
        if(!(entity.level() instanceof ServerLevel)||amount<=0||!entity.hasEffect(BrewingEffects.DELAY))return target;
        long due=entity.level().getServer().overworld().getGameTime()+BrewingData.data().get("damage_delay_ticks").getAsInt();
        var debts=new ArrayList<>(entity.getAttachedOrCreate(DEBTS));
        // Coalesce hits in the same server tick without extending older deadlines.
        if(!debts.isEmpty()&&debts.getLast().due()==due){var last=debts.removeLast();debts.add(new Debt(due,last.amount()+amount));}
        else debts.add(new Debt(due,amount));
        entity.setAttached(DEBTS,List.copyOf(debts));return entity.getHealth();
    }
    public static void tick(LivingEntity entity){
        if(!(entity.level() instanceof ServerLevel world))return;
        if(!entity.isAlive()){entity.removeAttached(DEBTS);return;}
        var debts=entity.getAttached(DEBTS);if(debts==null||debts.isEmpty())return;
        long now=world.getServer().overworld().getGameTime();int first=-1;
        for(int i=0;i<debts.size();i++)if(debts.get(i).due()<=now&&(first<0||debts.get(i).due()<debts.get(first).due()))first=i;
        if(first<0)return;
        // Keep separate hit deadlines. Even after reconnect, overdue hits pay individually.
        var waiting=new ArrayList<>(debts);float payable=waiting.remove(first).amount();
        // Commit the debt once, then apply exactly the previously mitigated amount. New absorption,
        // armor, milk, re-drinking, invulnerability frames and reconnects cannot forgive it.
        entity.setAttached(DEBTS,List.copyOf(waiting));
        DamageSource source=source(entity);entity.getCombatTracker().recordDamage(source,payable);
        entity.setHealth(entity.getHealth()-payable);world.broadcastDamageEvent(entity,source);
        if(entity.isDeadOrDying())entity.die(source);
    }
    public static void initialize(){net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity,source)->entity.removeAttached(DEBTS));}
}
