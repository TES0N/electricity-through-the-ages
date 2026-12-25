package dev.hector.electricity.client.guide;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A small 3D renderer for the build guide. Every face of every model box is an affine-mapped textured quad, drawn
 * back to front, so the guide can turn freely without depending on any other mod or on loader render hooks.
 */
public final class StructureView {
    /** A block to draw. Positions are in blocks and may be fractional while a block drops in. */
    public record Block(String blockId, boolean lit, float x, float y, float z, int color, int key) {
    }

    private record Quad(int key, float ox, float oy, float ux, float uy, float vx, float vy) {
    }

    private record BoxRef(Block block, BlockModels.Box box, float depth, boolean full) {
    }

    private static final float[] SHADE = {0.5f, 1.0f, 0.8f, 0.8f, 0.62f, 0.62f};
    private static final int[][] NORMALS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    private static final int K = 64;

    public float yaw = 148f;
    public float pitch = 28f;
    public float zoom = 1f;

    private float originX;
    private float originY;
    private float scale;
    private float centerX;
    private float centerY;
    private float centerZ;
    private float cosYaw;
    private float sinYaw;
    private float cosPitch;
    private float sinPitch;
    private final List<Quad> quads = new ArrayList<>();
    private int hovered = -1;

    /** Fits the camera to a box of blocks, min inclusive and max exclusive, inside a screen rectangle. */
    public void frame(int left, int top, int width, int height, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        centerX = (minX + maxX) / 2f;
        centerY = (minY + maxY) / 2f;
        centerZ = (minZ + maxZ) / 2f;
        float dx = maxX - minX;
        float dy = maxY - minY;
        float dz = maxZ - minZ;
        float radius = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / 2f;
        scale = Math.min(width, height) * 0.47f / Math.max(0.8f, radius) * zoom;
        originX = left + width / 2f;
        originY = top + height / 2f;
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        cosYaw = (float) Math.cos(yawRad);
        sinYaw = (float) Math.sin(yawRad);
        cosPitch = (float) Math.cos(pitchRad);
        sinPitch = (float) Math.sin(pitchRad);
    }

    /** Screen x, screen y, and depth (bigger is nearer) of a point in blocks. */
    public float[] project(float x, float y, float z) {
        float px = x - centerX;
        float py = y - centerY;
        float pz = z - centerZ;
        float x1 = px * cosYaw - pz * sinYaw;
        float z1 = px * sinYaw + pz * cosYaw;
        float y2 = py * cosPitch - z1 * sinPitch;
        float z2 = py * sinPitch + z1 * cosPitch;
        return new float[]{originX + x1 * scale, originY - y2 * scale, z2};
    }

    private float facing(int[] normal) {
        float z1 = normal[0] * sinYaw + normal[2] * cosYaw;
        return normal[1] * sinPitch + z1 * cosPitch;
    }

    public float scale() {
        return scale;
    }

    /** Draws a checkered floor under the given cells, at height y. */
    public void floor(GuiGraphicsExtractor graphics, int minX, int minZ, int maxX, int maxZ, float y, int light, int dark) {
        if (facing(NORMALS[1]) <= 0) {
            return;
        }
        for (int x = minX; x < maxX; x++) {
            for (int z = minZ; z < maxZ; z++) {
                float[] o = project(x, y, z);
                float[] u = project(x + 1, y, z);
                float[] v = project(x, y, z + 1);
                quad(graphics, o, u, v, ((x + z) & 1) == 0 ? light : dark);
            }
        }
    }

    /** Draws the blocks back to front and remembers their faces for {@link #pick}. */
    public void draw(GuiGraphicsExtractor graphics, List<Block> blocks, long millis) {
        quads.clear();
        Set<Long> solid = new HashSet<>();
        for (Block block : blocks) {
            if (isAligned(block) && (block.color() >>> 24) == 0xFF && BlockModels.get(block.blockId(), block.lit()).fullCube()) {
                solid.add(key(Math.round(block.x()), Math.round(block.y()), Math.round(block.z())));
            }
        }
        List<BoxRef> boxes = new ArrayList<>();
        for (Block block : blocks) {
            BlockModels.Model model = BlockModels.get(block.blockId(), block.lit());
            for (BlockModels.Box box : model.boxes()) {
                float cx = block.x() + (box.from()[0] + box.to()[0]) / 32f;
                float cy = block.y() + (box.from()[1] + box.to()[1]) / 32f;
                float cz = block.z() + (box.from()[2] + box.to()[2]) / 32f;
                boxes.add(new BoxRef(block, box, project(cx, cy, cz)[2], model.fullCube()));
            }
        }
        boxes.sort(Comparator.comparingDouble(BoxRef::depth));
        for (BoxRef ref : boxes) {
            drawBox(graphics, ref, solid, millis);
        }
    }

    private void drawBox(GuiGraphicsExtractor graphics, BoxRef ref, Set<Long> solid, long millis) {
        Block block = ref.block();
        float[] f = {ref.box().from()[0] / 16f, ref.box().from()[1] / 16f, ref.box().from()[2] / 16f};
        float[] t = {ref.box().to()[0] / 16f, ref.box().to()[1] / 16f, ref.box().to()[2] / 16f};
        for (int face = 0; face < 6; face++) {
            BlockModels.Face texture = ref.box().faces()[face];
            if (texture == null || facing(NORMALS[face]) <= 0.001f) {
                continue;
            }
            if (ref.full() && isAligned(block) && (block.color() >>> 24) == 0xFF) {
                int[] n = NORMALS[face];
                if (solid.contains(key(Math.round(block.x()) + n[0], Math.round(block.y()) + n[1], Math.round(block.z()) + n[2]))) {
                    continue;
                }
            }
            float[][] corners = corners(face, f, t);
            float[][] screen = new float[4][];
            for (int i = 0; i < 4; i++) {
                screen[i] = project(block.x() + corners[i][0], block.y() + corners[i][1], block.z() + corners[i][2]);
            }
            int turn = ((texture.rotation() / 90) % 4 + 4) % 4;
            float[] o = screen[turn];
            float[] u = screen[(turn + 1) % 4];
            float[] v = screen[(turn + 3) % 4];
            int color = shade(block.color(), SHADE[face]);
            int frame = texture.frames() <= 1 ? 0 : (int) ((millis / 50L / texture.frameTime()) % texture.frames());
            textured(graphics, texture, frame, o, u, v, color);
            quads.add(new Quad(block.key(), o[0], o[1], u[0] - o[0], u[1] - o[1], v[0] - o[0], v[1] - o[1]));
            if (block.key() >= 0 && block.key() == hovered) {
                quad(graphics, o, u, v, 0x46FFFFFF);
            }
        }
    }

    /** Corners of a face in order top-left, top-right, bottom-right, bottom-left, as the texture sees them. */
    private static float[][] corners(int face, float[] f, float[] t) {
        float[] tl;
        float[] tr;
        float[] bl;
        switch (face) {
            case 0 -> {
                tl = new float[]{f[0], f[1], t[2]};
                tr = new float[]{t[0], f[1], t[2]};
                bl = new float[]{f[0], f[1], f[2]};
            }
            case 1 -> {
                tl = new float[]{f[0], t[1], f[2]};
                tr = new float[]{t[0], t[1], f[2]};
                bl = new float[]{f[0], t[1], t[2]};
            }
            case 2 -> {
                tl = new float[]{t[0], t[1], f[2]};
                tr = new float[]{f[0], t[1], f[2]};
                bl = new float[]{t[0], f[1], f[2]};
            }
            case 3 -> {
                tl = new float[]{f[0], t[1], t[2]};
                tr = new float[]{t[0], t[1], t[2]};
                bl = new float[]{f[0], f[1], t[2]};
            }
            case 4 -> {
                tl = new float[]{f[0], t[1], f[2]};
                tr = new float[]{f[0], t[1], t[2]};
                bl = new float[]{f[0], f[1], f[2]};
            }
            default -> {
                tl = new float[]{t[0], t[1], t[2]};
                tr = new float[]{t[0], t[1], f[2]};
                bl = new float[]{t[0], f[1], t[2]};
            }
        }
        float[] br = {tr[0] + bl[0] - tl[0], tr[1] + bl[1] - tl[1], tr[2] + bl[2] - tl[2]};
        return new float[][]{tl, tr, br, bl};
    }

    private void textured(GuiGraphicsExtractor graphics, BlockModels.Face face, int frame, float[] o, float[] u, float[] v, int color) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.mul(grown(o, u, v));
        int frames = Math.max(1, face.frames());
        graphics.blit(GuiPipeline.TEXTURED, face.texture(), 0, 0,
                face.u0() * K, (frame * 16 + face.v0()) * K, 1, 1,
                Math.round((face.u1() - face.u0()) * K), Math.round((face.v1() - face.v0()) * K),
                16 * K, 16 * K * frames, color);
        pose.popMatrix();
    }

    /** A flat colored parallelogram. */
    public void quad(GuiGraphicsExtractor graphics, float[] o, float[] u, float[] v, int color) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.mul(grown(o, u, v));
        graphics.fill(0, 0, 1, 1, color);
        pose.popMatrix();
    }

    /** The affine map from the unit square to the face, grown by a third of a pixel so that neighbors leave no seams. */
    private static Matrix3x2f grown(float[] o, float[] u, float[] v) {
        float ux = u[0] - o[0];
        float uy = u[1] - o[1];
        float vx = v[0] - o[0];
        float vy = v[1] - o[1];
        float lu = (float) Math.sqrt(ux * ux + uy * uy);
        float lv = (float) Math.sqrt(vx * vx + vy * vy);
        float gu = lu > 0.01f ? 0.35f / lu : 0f;
        float gv = lv > 0.01f ? 0.35f / lv : 0f;
        return new Matrix3x2f(
                ux * (1 + 2 * gu), uy * (1 + 2 * gu),
                vx * (1 + 2 * gv), vy * (1 + 2 * gv),
                o[0] - ux * gu - vx * gv, o[1] - uy * gu - vy * gv);
    }

    /** The key of the nearest block face under the point, or -1. */
    public int pick(double x, double y) {
        for (int i = quads.size() - 1; i >= 0; i--) {
            Quad q = quads.get(i);
            if (q.key() < 0) {
                continue;
            }
            float det = q.ux() * q.vy() - q.uy() * q.vx();
            if (Math.abs(det) < 1e-4f) {
                continue;
            }
            float px = (float) x - q.ox();
            float py = (float) y - q.oy();
            float s = (px * q.vy() - py * q.vx()) / det;
            float t = (q.ux() * py - q.uy() * px) / det;
            if (s >= 0 && s <= 1 && t >= 0 && t <= 1) {
                return q.key();
            }
        }
        return -1;
    }

    public void setHovered(int key) {
        hovered = key;
    }

    /** A straight line of the given width. */
    public static void line(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.5f) {
            return;
        }
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.mul(new Matrix3x2f(dx / length, dy / length, -dy / length, dx / length, x0, y0));
        pose.mul(new Matrix3x2f(length, 0, 0, 1, 0, -0.5f));
        graphics.fill(0, 0, 1, 1, color);
        pose.popMatrix();
    }

    private static boolean isAligned(Block block) {
        return Math.abs(block.x() - Math.round(block.x())) < 0.001f
                && Math.abs(block.y() - Math.round(block.y())) < 0.001f
                && Math.abs(block.z() - Math.round(block.z())) < 0.001f;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
    }

    private static int shade(int color, float factor) {
        int a = color >>> 24;
        int r = (int) (((color >> 16) & 0xFF) * factor);
        int g = (int) (((color >> 8) & 0xFF) * factor);
        int b = (int) ((color & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
