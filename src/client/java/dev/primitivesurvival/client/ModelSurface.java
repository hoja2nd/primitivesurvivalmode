package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.carcass.ProjectileImpact;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Finds a rendered face, then keeps its point and direction in that part's coordinates. */
public final class ModelSurface {
    private static final float EPSILON = 1.0e-5F;

    public record Anchor(List<String> path, Vec3 point, Vec3 direction) {}

    private Anchor intersection;
    private double hitDistance = Double.POSITIVE_INFINITY;
    private Anchor closest;
    private double surfaceDistance = Double.POSITIVE_INFINITY;
    private float surfaceIncidence = Float.POSITIVE_INFINITY;

    public static Anchor resolve(ModelPart root, Matrix4fc modelToBody, ProjectileImpact impact) {
        if (impact.direction().lengthSqr() < EPSILON) return null;
        var result = new ModelSurface();
        result.visit(root, modelToBody, new ArrayList<>(), impact);
        return result.hitDistance <= Math.sqrt(result.surfaceDistance) + .5 ? result.intersection : result.closest;
    }

    private void visit(ModelPart part, Matrix4fc parent, ArrayList<String> path, ProjectileImpact impact) {
        if (!part.visible) return;
        var pose = new PoseStack();
        part.translateAndRotate(pose);
        var toBody = new Matrix4f(parent).mul(pose.last().pose());
        if (Math.abs(toBody.determinant3x3()) < EPSILON * EPSILON) return;
        var toPart = toBody.invert(new Matrix4f());
        var point = toPart.transformPosition(impact.point().toVector3f());
        var direction = toPart.transformDirection(impact.direction().toVector3f());
        var geometry = (ArmPartAccessor) (Object) part;
        if (!part.skipDraw) {
            for (var cube : geometry.primitive$cubes()) {
                for (var face : cube.polygons) checkFace(face, toBody, point, direction, path);
            }
        }
        for (var child : geometry.primitive$children().entrySet()) {
            path.add(child.getKey());
            visit(child.getValue(), toBody, path, impact);
            path.removeLast();
        }
    }

    private void checkFace(ModelPart.Polygon face, Matrix4fc toBody, Vector3fc point, Vector3fc direction, List<String> path) {
        var min = new Vector3f(Float.POSITIVE_INFINITY);
        var max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (var vertex : face.vertices()) {
            var position = new Vector3f(vertex.worldX(), vertex.worldY(), vertex.worldZ());
            min.min(position);
            max.max(position);
        }
        // Native part faces are axis aligned in part space, including deformed cubes and thin planes.
        var nearest = new Vector3f(point).max(min).min(max);
        double separation = toBody.transformDirection(nearest.sub(point, new Vector3f())).lengthSquared();
        var incoming = new Vector3f(direction).normalize();
        float incidence = incoming.dot(face.normal());
        if (separation < surfaceDistance - EPSILON || (Math.abs(separation - surfaceDistance) <= EPSILON && incidence < surfaceIncidence)) {
            if (incidence > -.25F) incoming.fma(-.25F - incidence, face.normal());
            closest = anchor(path, nearest, incoming);
            surfaceDistance = separation;
            surfaceIncidence = incidence;
        }
        float inward = direction.dot(face.normal());
        if (inward >= -EPSILON) return;
        float alongRay = min.sub(point, new Vector3f()).dot(face.normal()) / inward;
        double distance = Math.abs(alongRay);
        if (distance >= hitDistance) return;
        var hit = new Vector3f(point).fma(alongRay, direction);
        if (hit.x < min.x - EPSILON || hit.x > max.x + EPSILON
            || hit.y < min.y - EPSILON || hit.y > max.y + EPSILON
            || hit.z < min.z - EPSILON || hit.z > max.z + EPSILON) return;
        intersection = anchor(path, hit, direction);
        hitDistance = distance;
    }

    private static Anchor anchor(List<String> path, Vector3fc point, Vector3fc direction) {
        return new Anchor(List.copyOf(path), new Vec3(point), new Vec3(direction).normalize());
    }
}
