package dev.primitivesurvival.tribes;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public record MercenaryView(int mode) implements CustomPacketPayload {
    public static final int FIRST_PERSON = 0, THIRD_PERSON_REAR = 1, THIRD_PERSON_FRONT = 2;
    public static final Type<MercenaryView> TYPE = new Type<>(Identifier.parse("primitive_survival:mercenary_view"));
    private static final AttachmentType<Integer> CAMERA_MODE = AttachmentRegistry.create(TYPE.id());

    @Override public Type<MercenaryView> type() {
        return TYPE;
    }

    static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, ByteBufCodecs.VAR_INT.map(MercenaryView::new, MercenaryView::mode));
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (view, context) -> {
            if (view.mode >= FIRST_PERSON && view.mode <= THIRD_PERSON_FRONT) context.player().setAttached(CAMERA_MODE, view.mode);
        });
    }

    static int mode(ServerPlayer player) {
        return player.getAttachedOrElse(CAMERA_MODE, FIRST_PERSON);
    }
}
