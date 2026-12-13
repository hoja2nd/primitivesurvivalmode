package dev.primitivesurvival.mounts;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
/** A saved/synchronized game-tick deadline; visuals never extend the real three-second snare. */
public final class BolaBindings {
    public static final AttachmentType<Long> UNTIL=AttachmentRegistry.create(Identifier.parse("primitive_survival:bola_binding_until"),b->b.persistent(Codec.LONG).syncWith(ByteBufCodecs.VAR_LONG,AttachmentSyncPredicate.all()));
    public static void initialize(){}
    public static void bind(Entity entity){entity.setAttached(UNTIL,entity.level().getGameTime()+60);}
    public static boolean active(Entity entity){return entity.isAlive()&&entity.getAttachedOrElse(UNTIL,0L)>entity.level().getGameTime();}
}
