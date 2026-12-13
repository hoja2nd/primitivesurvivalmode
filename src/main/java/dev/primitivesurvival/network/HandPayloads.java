package dev.primitivesurvival.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class HandPayloads {
    public record Request(String json) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(Identifier.parse("primitive_survival:hand_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of((b, p) -> b.writeUtf(p.json, 8192), b -> new Request(b.readUtf(8192)));
        @Override public Type<Request> type() { return TYPE; }
    }
    public record Sync(String json) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(Identifier.parse("primitive_survival:hand_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of((b, p) -> b.writeUtf(p.json, 1048576), b -> new Sync(b.readUtf(1048576)));
        @Override public Type<Sync> type() { return TYPE; }
    }
}
