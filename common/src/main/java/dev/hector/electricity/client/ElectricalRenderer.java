package dev.hector.electricity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.hector.electricity.block.ElectricalBlock;
import dev.hector.electricity.block.ElectricalBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Spins the industrial wind turbine blades while the hub is lit. Other machines draw nothing here. */
public final class ElectricalRenderer implements BlockEntityRenderer<ElectricalBlockEntity, ElectricalRenderer.State> {
    private static final Identifier BLADE = Identifier.fromNamespaceAndPath("electricity_through_the_ages", "textures/block/turbine_blade.png");

    public static final class State extends BlockEntityRenderState {
        public boolean spinning;
        public float angle;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ElectricalBlockEntity blockEntity, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(blockEntity, state, overlay);
        state.spinning = "modern_wind_turbine".equals(blockEntity.machineId())
                && blockEntity.getBlockState().hasProperty(ElectricalBlock.LIT)
                && blockEntity.getBlockState().getValue(ElectricalBlock.LIT);
        long time = blockEntity.getLevel() == null ? 0L : blockEntity.getLevel().getGameTime();
        state.angle = (time + partialTick) * 12.0f;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.spinning) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5, 0.55, 0.18);
        poseStack.last().rotate(Axis.ZP.rotationDegrees(state.angle));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BLADE), (pose, consumer) -> {
            blade(pose, consumer, state.lightCoords, 0.0f);
            blade(pose, consumer, state.lightCoords, 120.0f);
            blade(pose, consumer, state.lightCoords, 240.0f);
        });
        poseStack.popPose();
    }

    private static void blade(PoseStack.Pose pose, VertexConsumer consumer, int light, float degrees) {
        float radians = (float) Math.toRadians(degrees);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float[] rootLeft = rotate(-0.20f, 0.10f, cos, sin);
        float[] rootRight = rotate(0.20f, 0.10f, cos, sin);
        float[] tipRight = rotate(0.08f, 1.65f, cos, sin);
        float[] tipLeft = rotate(-0.08f, 1.65f, cos, sin);
        // A solid tapered blade, drawn from both sides so it reads from behind the turbine too.
        quad(pose, consumer, light, rootLeft, rootRight, tipRight, tipLeft);
        quad(pose, consumer, light, tipLeft, tipRight, rootRight, rootLeft);
    }

    private static float[] rotate(float x, float y, float cos, float sin) {
        return new float[] {x * cos - y * sin, x * sin + y * cos};
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int light, float[] a, float[] b, float[] c, float[] d) {
        vertex(pose, consumer, light, a[0], a[1], 0.0f, 0.0f, 1.0f);
        vertex(pose, consumer, light, b[0], b[1], 0.0f, 1.0f, 1.0f);
        vertex(pose, consumer, light, c[0], c[1], 0.0f, 1.0f, 0.0f);
        vertex(pose, consumer, light, d[0], d[1], 0.0f, 0.0f, 0.0f);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0f, 0.0f, 1.0f);
    }
}
