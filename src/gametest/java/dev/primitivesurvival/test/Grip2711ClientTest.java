package dev.primitivesurvival.test;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;

/** Actual item-pass probe; the latest requested native hand binding supersedes clockwise90. */
public final class Grip2711ClientTest implements FabricClientGameTest {
    public static volatile boolean tracking;public static volatile Matrix4f item;public static volatile HumanoidArm side;
    public static void capture(PoseStack p,HumanoidArm arm){if(tracking){item=new Matrix4f(RenderSystem.getModelViewStack()).mul(p.last().pose());side=arm;}}
    @Override public void runTest(ClientGameTestContext c){new Grip2712ClientTest().runTest(c);}
}
