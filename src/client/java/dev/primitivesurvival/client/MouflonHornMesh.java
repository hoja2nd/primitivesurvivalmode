package dev.primitivesurvival.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

/** One tapered horn profile for the animal and the side-mounted helmet decoration. */
final class MouflonHornMesh {
    private record Section(float x, float y, float z, float halfHeight, float halfDepth) {}
    private record Texture(int x, int y, int faceWidth, int length, int width, int height) {}

    private static final Texture HELMET = new Texture(0, 0, 4, 14, 16, 16);
    private static final Texture ANIMAL = new Texture(64, 64, 4, 24, 128, 96);

    // The broad root leaves the head sideways, rises over the ear, curls back and down,
    // then comes forward again with a narrow tip.
    private static final List<Section> SECTIONS = List.of(
        new Section(0, 0, 0, 1.38F, 1.34F),
        new Section(.82F, 0, 0, 1.30F, 1.24F),
        new Section(1.46F, -.92F, .70F, 1.21F, 1.15F),
        new Section(1.96F, -1.84F, 1.90F, 1.12F, 1.04F),
        new Section(2.31F, -2.04F, 3.22F, 1.04F, .98F),
        new Section(2.59F, -1.70F, 4.54F, .93F, .89F),
        new Section(2.78F, -.77F, 5.53F, .81F, .78F),
        new Section(2.86F, .60F, 5.92F, .69F, .66F),
        new Section(2.83F, 1.94F, 5.59F, .56F, .55F),
        new Section(2.70F, 2.85F, 4.65F, .42F, .42F),
        new Section(2.51F, 3.11F, 3.33F, .29F, .33F),
        new Section(2.31F, 2.79F, 2.22F, .17F, .22F),
        new Section(2.19F, 2.09F, 1.39F, .06F, .08F)
    );

    static ModelPart helmet(int side) {
        return bake(side, HELMET);
    }

    static ModelPart animal(int side) {
        return bake(side, ANIMAL);
    }

    private static ModelPart bake(int side, Texture texture) {
        var polygons = new ArrayList<ModelPart.Polygon>();
        var depth = new Vector3f(0, 0, 1);
        var base = ring(0, side, depth);
        float cap = texture.y + texture.length;
        polygons.add(face(side, texture, base[0], base[3], base[2], base[1],
            texture.x, cap, texture.x + texture.faceWidth, cap + 2));
        var from = base;
        int segments = SECTIONS.size() - 1;
        for (int segment = 0; segment < segments; segment++) {
            var to = ring(segment + 1, side, depth);
            float v0 = texture.y + texture.length * segment / (float) segments;
            float v1 = texture.y + texture.length * (segment + 1) / (float) segments;
            for (int around = 0; around < from.length; around++) {
                int next = (around + 1) % from.length;
                int u0 = texture.x + around * texture.faceWidth;
                polygons.add(face(side, texture, from[around], from[next], to[next], to[around],
                    u0, v0, u0 + texture.faceWidth, v1));
            }
            from = to;
        }
        polygons.add(face(side, texture, from[0], from[1], from[2], from[3],
            texture.x + texture.faceWidth, cap, texture.x + texture.faceWidth * 2, cap + 2));

        var min = new Vector3f(Float.POSITIVE_INFINITY);
        var max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (var polygon : polygons) for (var vertex : polygon.vertices()) {
            min.min(new Vector3f(vertex.x(), vertex.y(), vertex.z()));
            max.max(new Vector3f(vertex.x(), vertex.y(), vertex.z()));
        }
        var mesh = new SkinMeshCube(min.x, min.y, min.z, max.x-min.x, max.y-min.y, max.z-min.z);
        mesh.faces(polygons.toArray(ModelPart.Polygon[]::new));
        return new ModelPart(List.of(mesh), Map.of());
    }

    private static Vector3f[] ring(int index, int side, Vector3f depth) {
        var section = SECTIONS.get(index);
        var previous = SECTIONS.get(Math.max(0, index - 1));
        var next = SECTIONS.get(Math.min(SECTIONS.size() - 1, index + 1));
        var tangent = new Vector3f(next.x - previous.x, next.y - previous.y, next.z - previous.z).normalize();
        // Carry the existing texture axes around the bend so sections do not twist at its crest.
        depth.fma(-depth.dot(tangent), tangent).normalize();
        var up = new Vector3f(depth).cross(tangent).mul(section.halfHeight);
        var front = new Vector3f(depth).mul(-section.halfDepth);
        up.x *= side;
        front.x *= side;
        var center = new Vector3f(side * section.x, section.y, section.z);
        return new Vector3f[] {
            new Vector3f(center).sub(up).add(front),
            new Vector3f(center).add(up).add(front),
            new Vector3f(center).add(up).sub(front),
            new Vector3f(center).sub(up).sub(front)
        };
    }

    private static ModelPart.Polygon face(int side, Texture texture, Vector3f a, Vector3f b, Vector3f c, Vector3f d,
                                          float u0, float v0, float u1, float v1) {
        var vertices = new ModelPart.Vertex[] {
            vertex(texture, a, u0 + .15F, v0 + .08F), vertex(texture, b, u1 - .15F, v0 + .08F),
            vertex(texture, c, u1 - .15F, v1 - .08F), vertex(texture, d, u0 + .15F, v1 - .08F)
        };
        var normal = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a)).normalize();
        if (side < 0) {
            var swap = vertices[1];
            vertices[1] = vertices[3];
            vertices[3] = swap;
            normal.negate();
        }
        return new ModelPart.Polygon(vertices, normal);
    }

    private static ModelPart.Vertex vertex(Texture texture, Vector3f point, float u, float v) {
        return new ModelPart.Vertex(point.x, point.y, point.z, u / texture.width, v / texture.height);
    }

    private MouflonHornMesh() {}
}
