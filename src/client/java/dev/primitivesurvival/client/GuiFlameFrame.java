package dev.primitivesurvival.client;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
/** The GUI's world-up basis while submitting one avatar or item; never leaks into the world renderer. */
public final class GuiFlameFrame {
    private static final ThreadLocal<Vector3f> UP=new ThreadLocal<>();
    public static Vector3f push(Matrix4fc frame){var previous=UP.get();UP.set(frame.transformDirection(0,1,0,new Vector3f()).normalize());return previous;}
    public static void restore(Vector3f previous){if(previous==null)UP.remove();else UP.set(previous);}
    public static Vector3f up(){var value=UP.get();return value==null?null:new Vector3f(value);}
}
