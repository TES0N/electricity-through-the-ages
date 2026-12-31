package dev.hector.electricity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.hector.electricity.engine.WireLanes;
import dev.hector.electricity.wire.WireBundleBlockEntity;
import dev.hector.electricity.wire.WireGeometry;
import dev.hector.electricity.wire.Wiring;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Draws each wire in a bundle as its own colored, insulated conductor. Thicker for higher voltage. */
public final class WireRenderer implements BlockEntityRenderer<WireBundleBlockEntity, WireRenderer.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("electricity_through_the_ages", "textures/block/wire_insulation.png");

    /** One box in pixels with its ARGB color. */
    public record Box(double[] box, int color) {
    }

    public static final class State extends BlockEntityRenderState {
        public final List<Box> boxes = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WireBundleBlockEntity bundle, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(bundle, state, overlay);
        state.boxes.clear();
        if (bundle.getLevel() == null) {
            return;
        }
        WireLanes lanes = bundle.lanes();
        for (int lane : lanes.starts()) {
            WireLanes.Wire wire = lanes.at(lane);
            boolean[] linked = Wiring.linkedSides(bundle.getLevel(), bundle.getBlockPos(), lane, wire.conductor());
            boolean[] drawn = WireGeometry.drawnSides(linked, bundle.axis());
            for (double[] box : WireGeometry.boxes(lane, wire, drawn)) {
                state.boxes.add(new Box(box, wire.conductor().color()));
            }
            if (wire.conductor().tracer() != 0) {
                double[] p = WireGeometry.point(lane, wire.gauge());
                double h = WireGeometry.half(wire.gauge());
                for (Direction direction : Direction.values()) {
                    if (!drawn[direction.ordinal()]) {
                        continue;
                    }
                    // A thin stripe along the top of horizontal arms, and along the east side of vertical ones.
                    double[] stripe = direction.getAxis() == Direction.Axis.Y
                            ? new double[] {p[0] + h - 0.05, 0, p[2] - 0.35, p[0] + h + 0.12, 16, p[2] + 0.35}
                            : direction.getAxis() == Direction.Axis.X
                            ? new double[] {0, p[1] + h - 0.05, p[2] - 0.35, 16, p[1] + h + 0.12, p[2] + 0.35}
                            : new double[] {p[0] - 0.35, p[1] + h - 0.05, 0, p[0] + 0.35, p[1] + h + 0.12, 16};
                    int axis = direction.getAxis().ordinal();
                    if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                        stripe[axis] = p[axis];
                    } else {
                        stripe[axis + 3] = p[axis];
                    }
                    state.boxes.add(new Box(stripe, wire.conductor().tracer()));
                }
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.boxes.isEmpty()) {
            return;
        }
        List<Box> boxes = List.copyOf(state.boxes);
        int light = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, consumer) -> {
            for (Box box : boxes) {
                cube(pose, consumer, light, box.box(), box.color());
            }
        });
    }

    private static void cube(PoseStack.Pose pose, VertexConsumer consumer, int light, double[] b, int color) {
        float x0 = (float) (b[0] / 16.0);
        float y0 = (float) (b[1] / 16.0);
        float z0 = (float) (b[2] / 16.0);
        float x1 = (float) (b[3] / 16.0);
        float y1 = (float) (b[4] / 16.0);
        float z1 = (float) (b[5] / 16.0);
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int bl = color & 255;
        // Up
        quad(pose, consumer, light, r, g, bl, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        // Down
        quad(pose, consumer, light, r, g, bl, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        // North
        quad(pose, consumer, light, r, g, bl, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        // South
        quad(pose, consumer, light, r, g, bl, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        // West
        quad(pose, consumer, light, r, g, bl, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        // East
        quad(pose, consumer, light, r, g, bl, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int light, int r, int g, int b, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, ax, ay, az, 0.0f, 0.0f);
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, bx, by, bz, 0.0f, 1.0f);
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, cx, cy, cz, 1.0f, 1.0f);
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, dx, dy, dz, 1.0f, 0.0f);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, int r, int g, int b, float nx, float ny, float nz,
                               float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(r, g, b, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
