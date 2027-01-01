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
        @Override
        public boolean equals(Object other) {
            return other instanceof Box box
                    && color == box.color
                    && java.util.Arrays.equals(this.box, box.box);
        }

        @Override
        public int hashCode() {
            return 31 * java.util.Arrays.hashCode(box) + color;
        }

        @Override
        public String toString() {
            return "Box" + java.util.Arrays.toString(box) + " color=" + color;
        }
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
        double dx = b[3] - b[0];
        double dy = b[4] - b[1];
        double dz = b[5] - b[2];
        double longest = Math.max(dx, Math.max(dy, dz));
        double shortest = Math.min(dx, Math.min(dy, dz));
        // The knot is a cube at the lane point. Arms already pass through that point, so drawing the cube
        // leaves a square collar around the round conductor. Skip it.
        if (Math.abs(dx - dy) < 0.05 && Math.abs(dy - dz) < 0.05) {
            return;
        }
        // Arms become octagonal insulated conductors. A lane near one edge makes the arm toward that edge
        // only a little longer than it is thick, so the length test stays loose.
        if (longest > shortest * 1.15 && longest > 1.2) {
            prism(pose, consumer, light, b, color);
            return;
        }
        box(pose, consumer, light, b, color);
    }

    private static void prism(PoseStack.Pose pose, VertexConsumer consumer, int light, double[] b, int color) {
        int axis = 0;
        double dx = b[3] - b[0];
        double dy = b[4] - b[1];
        double dz = b[5] - b[2];
        if (dy >= dx && dy >= dz) {
            axis = 1;
        } else if (dz >= dx && dz >= dy) {
            axis = 2;
        }
        int u = (axis + 1) % 3;
        int v = (axis + 2) % 3;
        double cu = (b[u] + b[u + 3]) / 2.0;
        double cv = (b[v] + b[v + 3]) / 2.0;
        double ru = (b[u + 3] - b[u]) / 2.0;
        double rv = (b[v + 3] - b[v]) / 2.0;
        double radius = Math.min(ru, rv);
        double[][] ring = new double[8][2];
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(22.5 + i * 45.0);
            ring[i][0] = cu + radius * Math.cos(ang);
            ring[i][1] = cv + radius * Math.sin(ang);
        }
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int bl = color & 255;
        double a0 = b[axis];
        double a1 = b[axis + 3];
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) % 8;
            double[] p0 = point(axis, a0, u, ring[i][0], v, ring[i][1]);
            double[] p1 = point(axis, a1, u, ring[i][0], v, ring[i][1]);
            double[] p2 = point(axis, a1, u, ring[j][0], v, ring[j][1]);
            double[] p3 = point(axis, a0, u, ring[j][0], v, ring[j][1]);
            double midU = (ring[i][0] + ring[j][0]) / 2.0 - cu;
            double midV = (ring[i][1] + ring[j][1]) / 2.0 - cv;
            float[] n = new float[3];
            n[u] = (float) midU;
            n[v] = (float) midV;
            double lift = 0.62 + 0.38 * Math.max(0.0, n[1] / Math.max(radius, 0.001));
            if (axis == 1) {
                lift = 0.55 + 0.35 * (i / 7.0);
            }
            int rr = clamp(r * lift);
            int gg = clamp(g * lift);
            int bb = clamp(bl * lift);
            float v0 = i / 8.0f;
            float v1 = (i + 1) / 8.0f;
            face(pose, consumer, light, rr, gg, bb, n[0], n[1], n[2], p0, p1, p2, p3, 0.0f, v0, 1.0f, v1);
            face(pose, consumer, light, rr, gg, bb, -n[0], -n[1], -n[2], p0, p3, p2, p1, 0.0f, v0, 1.0f, v1);
        }
    }

    private static double[] point(int axis, double along, int u, double uu, int v, double vv) {
        double[] p = new double[3];
        p[axis] = along / 16.0;
        p[u] = uu / 16.0;
        p[v] = vv / 16.0;
        return p;
    }

    private static int clamp(double value) {
        return (int) Math.max(0, Math.min(255, Math.round(value)));
    }

    private static void face(PoseStack.Pose pose, VertexConsumer consumer, int light, int r, int g, int b,
                             float nx, float ny, float nz, double[] a, double[] c, double[] d, double[] e,
                             float u0, float v0, float u1, float v1) {
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, (float) a[0], (float) a[1], (float) a[2], u0, v0);
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, (float) c[0], (float) c[1], (float) c[2], u1, v0);
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, (float) d[0], (float) d[1], (float) d[2], u1, v1);
        vertex(pose, consumer, light, r, g, b, nx, ny, nz, (float) e[0], (float) e[1], (float) e[2], u0, v1);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer consumer, int light, double[] b, int color) {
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
