package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.equipment.TrophyFurs;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class TrophyFurModels {
    private record Fit(String kind, boolean overHelmet) {}
    private static final Map<HumanoidModel<?>, Map<Fit, FurModel>> MODELS = new WeakHashMap<>();

    private static CubeListBuilder box(int u, int v, float x, float y, float z, int w, int h, int d) {
        return CubeListBuilder.create().texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    private static LayerDefinition geometry(String kind, PartPose headPose, float crown) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create(), headPose);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        for (String part : new String[]{"body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        var fur = head.addOrReplaceChild("pelt", box(0, 0, -6, -9.25F, -5, 12, 4, 10), PartPose.offset(0, crown, 0));
        if (kind.endsWith("fox")) {
            foxFace(fur);
            var tail = head.addOrReplaceChild("tail", box(20, 22, -2, 0, -2, 4, 7, 4),
                PartPose.offsetAndRotation(0, -6.7F + crown, 5.1F, .26F, 0, 0));
            var brush = tail.addOrReplaceChild("brush", box(40, 22, -2.5F, -.5F, -2.5F, 5, 7, 5),
                PartPose.offsetAndRotation(0, 6.4F, 0, -.17F, 0, 0));
            brush.addOrReplaceChild("tip", box(64, 22, -1.5F, -.4F, -1.5F, 3, 4, 3),
                PartPose.offsetAndRotation(0, 6.3F, 0, -.19F, 0, 0));
        } else if (kind.endsWith("tiger")) {
            tigerFace(fur);
        } else {
            bearFace(fur, kind);
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    static ModelPart itemModel(String kind) {
        return geometry(kind, PartPose.ZERO, 0).bakeRoot().getChild("head");
    }

    static Identifier texture(String kind) {
        return Identifier.parse("primitive_survival:textures/entity/trophy_fur/" + kind + ".png");
    }

    private static void foxFace(PartDefinition fur) {
        var face = fur.addOrReplaceChild("face", box(46, 0, -5, -10.55F, -6, 10, 4, 7), PartPose.ZERO);
        face.addOrReplaceChild("muzzle", box(82, 0, -2, -8.1F, -8.5F, 4, 2, 3), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            face.addOrReplaceChild("ear_" + side, box(100, 0, -1, -1.85F, -.5F, 2, 2, 1),
                PartPose.offsetAndRotation(side * 3.85F, -10.2F, -4.4F, 0, 0, side * .075F));
            fur.addOrReplaceChild("cheek_" + side, box(0, 21, -1, 0, -3, 2, 2, 6),
                PartPose.offset(side * 4.9F, -7F, -2.1F));
        }
    }

    private static void bearFace(PartDefinition fur, String kind) {
        boolean panda = kind.equals("panda");
        boolean polar = kind.equals("polar_bear");
        int width = panda ? 12 : 8;
        float brow = polar ? -10.25F : -10.65F;
        // The panda's cheeks share the cap's nominal width. Recess the cheeks without changing their UVs.
        var cheeks = CubeListBuilder.create().texOffs(46, 0).addBox(-width / 2F, brow, -5.9F, width, 5, 8,
            new CubeDeformation(panda ? -.05F : 0F, 0, 0));
        var face = fur.addOrReplaceChild("face", cheeks,
            PartPose.offset(0, 0, polar ? -.55F : 0));
        int muzzleWidth = panda ? 6 : 5;
        face.addOrReplaceChild("muzzle",
            box(89, 0, -muzzleWidth / 2F, -8.1F, panda ? -7.3F : polar ? -9.1F : -7.7F,
                muzzleWidth, 3, panda ? 2 : 4), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            int ear = panda ? 3 : 2;
            face.addOrReplaceChild("ear_" + side, box(110, 0, -ear / 2F, -ear + .25F, -.5F, ear, ear, 1),
                PartPose.offset(side * (panda ? 5.25F : 3.75F), brow + .8F, panda ? -2.6F : -2.15F));
        }
    }

    private static void tigerFace(PartDefinition fur) {
        var face = fur.addOrReplaceChild("face", box(46, 0, -4, -11.2F, -5.4F, 8, 4, 7),
            PartPose.offset(0, 0, -.7F));
        face.addOrReplaceChild("muzzle", box(79, 0, -2, -8.9F, -7.7F, 4, 2, 4), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            face.addOrReplaceChild("ear_" + side, box(100, 0, -1, -2.4F, -.5F, 2, 3, 1),
                PartPose.offsetAndRotation(side * 3.25F, -10.3F, -.3F, -.12F, 0, side * .18F));
            fur.addOrReplaceChild("ruff_" + side, box(0, 21, -1.5F, 0, -3, 3, 4, 6),
                PartPose.offsetAndRotation(side * 4.75F, -7.2F, -.9F, 0, 0, side * .17F));
        }
    }

    private static FurModel create(Fit fit, HumanoidModel<?> armor) {
        float crown = fit.overHelmet() ? HelmetHornModels.shellBounds(armor)[1] + 8.5F : 0;
        ModelPart root = geometry(fit.kind(), armor.head.getInitialPose(), crown).bakeRoot();
        root.setInitialPose(armor.root().getInitialPose());
        root.resetPose();
        return new FurModel(root, armor instanceof ArmorStandArmorModel);
    }

    public static void submit(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidRenderState state,
                              HumanoidModel<?> armor) {
        String kind = TrophyFurs.appearance(state.headEquipment);
        if (kind.isEmpty()) return;
        var fit = new Fit(kind, !TrophyFurs.hide(state.headEquipment).isEmpty());
        var model = MODELS.computeIfAbsent(armor, ignored -> new HashMap<>()).computeIfAbsent(fit, key -> create(key, armor));
        collector.submitModel(model, state, pose, RenderTypes.entityCutout(texture(kind)), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }

    private static final class FurModel extends HumanoidModel<HumanoidRenderState> {
        private final boolean standPose;

        FurModel(ModelPart root, boolean standPose) {
            super(root);
            this.standPose = standPose;
        }

        @Override public void setupAnim(HumanoidRenderState state) {
            super.setupAnim(state);
            if (standPose && state instanceof ArmorStandRenderState stand) {
                head.xRot = (float)Math.toRadians(stand.headPose.x());
                head.yRot = (float)Math.toRadians(stand.headPose.y());
                head.zRot = (float)Math.toRadians(stand.headPose.z());
            }
            if (head.hasChild("tail")) {
                var tail = head.getChild("tail");
                tail.xRot += .08F * state.walkAnimationSpeed * (float)Math.sin(state.ageInTicks * .56F);
            }
        }
    }

    private TrophyFurModels() {}
}
