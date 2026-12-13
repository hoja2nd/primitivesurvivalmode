package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import dev.primitivesurvival.client.mixin.HeldFireRendererAccess;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SpectralArrowRenderer;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Pose;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class LodgedProjectileLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private static final double JAVELIN_PENETRATION = .20;
    private static final double ARROW_PENETRATION = .13;

    private final HeldFireRendererAccess renderer;
    private final ArrowModel arrowModel;

    public LodgedProjectileLayer(LivingEntityRenderer<?, S, M> renderer, EntityRendererProvider.Context context) {
        super(renderer);
        this.renderer = (HeldFireRendererAccess) renderer;
        arrowModel = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yaw, float pitch) {
        var frame = ((LodgedProjectiles.Carrier) state).primitive$projectiles();
        if (frame == null) return;
        var root = getParentModel().root();
        for (var visual : frame.projectiles()) {
            var tracked = visual.tracked();
            var anchor = tracked.anchor;
            if (anchor == null) {
                anchor = resolveAnchor(state, frame, tracked);
                tracked.anchor = anchor;
            }
            if (anchor == null) continue;
            pose.pushPose();
            if (placeOnPart(pose, root, anchor)) {
                double penetration = visual.javelin() ? JAVELIN_PENETRATION : ARROW_PENETRATION;
                if (orientProjectile(pose, anchor, penetration)) submitProjectile(pose, collector, light, state.outlineColor, visual);
            } else {
                // Some age and pose changes swap the active model or hide the original part.
                tracked.anchor = null;
            }
            pose.popPose();
        }
    }

    private static boolean orientProjectile(PoseStack pose, ModelSurface.Anchor anchor, double penetration) {
        var contact = anchor.point();
        pose.translate(contact.x, contact.y, contact.z);
        var heading = anchor.direction();
        pose.rotate(new Quaternionf().rotateTo(1, 0, 0, (float) heading.x, (float) heading.y, (float) heading.z));

        // Preserve the animated contact and shaft direction without inheriting the animal's scale or shear.
        var part = pose.last().pose();
        var forward = part.transformDirection(1, 0, 0, new Vector3f()).normalize();
        var up = part.transformDirection(0, 1, 0, new Vector3f());
        var side = forward.cross(up, new Vector3f()).normalize();
        if (!forward.isFinite() || !side.isFinite()) return false;
        side.cross(forward, up);
        var origin = part.getTranslation(new Vector3f());
        var rigid = new Matrix4f().set(
            forward.x, forward.y, forward.z, 0,
            up.x, up.y, up.z, 0,
            side.x, side.y, side.z, 0,
            origin.x, origin.y, origin.z, 1);
        pose.setIdentity();
        pose.mulPose(rigid);
        pose.translate(penetration, 0, 0);
        return true;
    }

    @SuppressWarnings("unchecked")
    private ModelSurface.Anchor resolveAnchor(S state, LodgedProjectiles.Frame frame, LodgedProjectiles.Tracked tracked) {
        var impact = tracked.impact;
        var source = impact.alreadyCarcass() ? null : (S) frame.livingReference();
        var model = getParentModel();
        if (source != null) {
            source.deathTime = 0;
            model.setupAnim(source);
        }
        var reference = referencePose(source == null ? state : source, frame, impact.alreadyCarcass());
        var result = ModelSurface.resolve(model.root(), reference.last().pose(), impact);
        if (source != null) model.setupAnim(state);
        return result;
    }

    private PoseStack referencePose(S state, LodgedProjectiles.Frame frame, boolean struckAsCarcass) {
        PoseStack pose = new PoseStack();
        float deathTime = state.deathTime;
        if (frame.carcass()) {
            if (struckAsCarcass) {
                pose.translate(0, frame.floorOffset(), 0);
                if (frame.supine()) {
                    pose.rotateDegrees(Axis.XP, -90);
                    pose.translate(0, -.45, 0);
                }
            } else {
                // The saved impact was still upright, even if no living frame was ever rendered.
                state.deathTime = 0;
            }
        }
        if (state.hasPose(Pose.SLEEPING) && state.bedOrientation != null) {
            var bed = state.bedOrientation;
            float offset = state.eyeHeight - .1F;
            pose.translate(-bed.getStepX() * offset, 0, -bed.getStepZ() * offset);
        }
        pose.scale(state.scale, state.scale, state.scale);
        renderer.primitive$fireRotations(state, pose, 0, state.scale);
        state.deathTime = deathTime;
        pose.scale(-1, -1, 1);
        renderer.primitive$fireScale(state, pose);
        pose.translate(0, -1.501F, 0);
        return pose;
    }

    private static boolean placeOnPart(PoseStack pose, ModelPart part, ModelSurface.Anchor anchor) {
        if (!part.visible) return false;
        part.translateAndRotate(pose);
        for (String name : anchor.path()) {
            part = ((ArmPartAccessor) (Object) part).primitive$children().get(name);
            if (part == null || !part.visible) return false;
            part.translateAndRotate(pose);
        }
        return !part.skipDraw;
    }

    private void submitProjectile(PoseStack pose, SubmitNodeCollector collector, int light, int outline, LodgedProjectiles.Visible visual) {
        if (visual.item() != null) {
            // The generated item texture points to the upper right. Seat the point, not its center.
            pose.translate(visual.javelin() ? -1.29F : -.62F, 0, 0);
            pose.rotateDegrees(Axis.ZP, -45);
            if (visual.javelin()) pose.scale(2, 2, 2);
            visual.item().submit(pose, collector, light, OverlayTexture.NO_OVERLAY, outline);
        } else {
            pose.translate(-.225F, 0, 0);
            var texture = visual.spectral() ? SpectralArrowRenderer.SPECTRAL_ARROW_LOCATION
                : visual.tipped() ? TippableArrowRenderer.TIPPED_ARROW_LOCATION : TippableArrowRenderer.NORMAL_ARROW_LOCATION;
            collector.submitModel(arrowModel, new ArrowRenderState(), pose, texture, light, OverlayTexture.NO_OVERLAY, outline);
        }
    }
}
