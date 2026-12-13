package dev.primitivesurvival.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public record JavelinShot(int playerId, InteractionHand hand, int chargeTicks) implements CustomPacketPayload {
    public static final Type<JavelinShot> TYPE = new Type<>(Identifier.parse("primitive_survival:javelin_shot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JavelinShot> CODEC = StreamCodec.of((buf, shot) -> {
        buf.writeVarInt(shot.playerId);
        buf.writeBoolean(shot.hand == InteractionHand.OFF_HAND);
        buf.writeVarInt(shot.chargeTicks);
    }, buf -> new JavelinShot(buf.readVarInt(), buf.readBoolean() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, buf.readVarInt()));

    @Override public Type<JavelinShot> type() { return TYPE; }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
    }

    public static void send(ServerPlayer shooter, InteractionHand hand, int chargeTicks) {
        var shot = new JavelinShot(shooter.getId(), hand, chargeTicks);
        if (shooter.connection != null && ServerPlayNetworking.canSend(shooter, TYPE)) ServerPlayNetworking.send(shooter, shot);
        for (var viewer : PlayerLookup.tracking(shooter)) {
            if (viewer != shooter && ServerPlayNetworking.canSend(viewer, TYPE)) ServerPlayNetworking.send(viewer, shot);
        }
    }
}
