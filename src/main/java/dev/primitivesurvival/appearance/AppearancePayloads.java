package dev.primitivesurvival.appearance;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class AppearancePayloads {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name){return new CustomPacketPayload.Type<>(Identifier.parse("primitive_survival:appearance_"+name));}
    public record Submit(AppearanceProfile profile) implements CustomPacketPayload {
        public static final Type<Submit> TYPE=AppearancePayloads.type("submit");
        public static final StreamCodec<RegistryFriendlyByteBuf,Submit> CODEC=StreamCodec.of((b,p)->AppearanceProfile.STREAM.encode(b,p.profile),b->new Submit(AppearanceProfile.STREAM.decode(b)));
        @Override public Type<Submit> type(){return TYPE;}
    }
    public record Open(AppearanceProfile profile) implements CustomPacketPayload {
        public static final Type<Open> TYPE=AppearancePayloads.type("open");
        public static final StreamCodec<RegistryFriendlyByteBuf,Open> CODEC=StreamCodec.of((b,p)->AppearanceProfile.STREAM.encode(b,p.profile),b->new Open(AppearanceProfile.STREAM.decode(b)));
        @Override public Type<Open> type(){return TYPE;}
    }
    public record State(UUID player,AppearanceProfile profile) implements CustomPacketPayload {
        public static final Type<State> TYPE=AppearancePayloads.type("state");
        public static final StreamCodec<RegistryFriendlyByteBuf,State> CODEC=StreamCodec.of((b,p)->{b.writeUUID(p.player);AppearanceProfile.STREAM.encode(b,p.profile);},b->new State(b.readUUID(),AppearanceProfile.STREAM.decode(b)));
        @Override public Type<State> type(){return TYPE;}
    }
    public record Result(boolean accepted) implements CustomPacketPayload {
        public static final Type<Result> TYPE=AppearancePayloads.type("result");
        public static final StreamCodec<RegistryFriendlyByteBuf,Result> CODEC=StreamCodec.of((b,p)->b.writeBoolean(p.accepted),b->new Result(b.readBoolean()));
        @Override public Type<Result> type(){return TYPE;}
    }
    public record Forget(UUID player) implements CustomPacketPayload {
        public static final Type<Forget> TYPE=AppearancePayloads.type("forget");
        public static final StreamCodec<RegistryFriendlyByteBuf,Forget> CODEC=StreamCodec.of((b,p)->b.writeUUID(p.player),b->new Forget(b.readUUID()));
        @Override public Type<Forget> type(){return TYPE;}
    }
    public record Closed() implements CustomPacketPayload {
        public static final Type<Closed> TYPE=AppearancePayloads.type("closed");
        public static final StreamCodec<RegistryFriendlyByteBuf,Closed> CODEC=StreamCodec.of((b,p)->{},b->new Closed());
        @Override public Type<Closed> type(){return TYPE;}
    }
}
