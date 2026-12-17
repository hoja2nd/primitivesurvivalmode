package dev.primitivesurvival.difficulty;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class DifficultyPayloads {
    public record Select(int value) implements CustomPacketPayload {
        public static final Type<Select> TYPE=new Type<>(Identifier.parse("primitive_survival:difficulty_select"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Select> CODEC=StreamCodec.of((b,p)->b.writeVarInt(p.value()),b->new Select(b.readVarInt()));
        public Type<Select> type(){return TYPE;}
    }
    public record State(int value,PrimitiveDifficulty.Era era) implements CustomPacketPayload {
        public static final Type<State> TYPE=new Type<>(Identifier.parse("primitive_survival:difficulty_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf,State> CODEC=StreamCodec.of((b,p)->b.writeVarInt(p.value()).writeBoolean(p.era()==PrimitiveDifficulty.Era.PRIMITIVE),b->new State(b.readVarInt(),b.readBoolean()?PrimitiveDifficulty.Era.PRIMITIVE:PrimitiveDifficulty.Era.ANCIENT));
        public Type<State> type(){return TYPE;}
    }
}
