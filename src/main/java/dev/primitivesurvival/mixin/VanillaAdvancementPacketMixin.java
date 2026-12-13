package dev.primitivesurvival.mixin;
import java.util.*;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Filter both server-created and remotely decoded packets, in every world. */
@Mixin(ClientboundUpdateAdvancementsPacket.class)
public abstract class VanillaAdvancementPacketMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static List<ClientboundUpdateAdvancementsPacket.PositionedAdvancement> primitive$added(List<ClientboundUpdateAdvancementsPacket.PositionedAdvancement> values){return values.stream().filter(v->!v.advancement().id().getNamespace().equals("minecraft")).toList();}
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static Map<Identifier,AdvancementProgress> primitive$progress(Map<Identifier,AdvancementProgress> values){var result=new HashMap<Identifier,AdvancementProgress>();values.forEach((id,value)->{if(!id.getNamespace().equals("minecraft"))result.put(id,value);});return result;}
}
