package dev.hector.electricity.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.hector.electricity.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads block models straight from the resource packs, so the build guide draws each block with the same boxes and
 * textures the world uses. Only plain cuboid elements are needed for this mod's machines.
 */
public final class BlockModels {
    /** Face order used everywhere in the guide. */
    public static final String[] FACES = {"down", "up", "north", "south", "west", "east"};

    /** A textured face. UVs are in model pixels, 0 to 16. Rotation is 0, 90, 180, or 270. */
    public record Face(Identifier texture, float u0, float v0, float u1, float v1, int rotation, int frames, int frameTime) {
    }

    /** One cuboid in model pixels, 0 to 16. A null face is not drawn. */
    public record Box(float[] from, float[] to, Face[] faces) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Box box
                    && java.util.Arrays.equals(from, box.from)
                    && java.util.Arrays.equals(to, box.to)
                    && java.util.Arrays.equals(faces, box.faces);
        }

        @Override
        public int hashCode() {
            int result = java.util.Arrays.hashCode(from);
            result = 31 * result + java.util.Arrays.hashCode(to);
            result = 31 * result + java.util.Arrays.hashCode(faces);
            return result;
        }

        @Override
        public String toString() {
            return "Box" + java.util.Arrays.toString(from) + java.util.Arrays.toString(to);
        }
    }

    public record Model(List<Box> boxes, boolean fullCube, List<String> problems) {
    }

    private static final Map<String, Model> MODELS = new HashMap<>();
    private static final Map<Identifier, int[]> TEXTURE_INFO = new HashMap<>();

    private BlockModels() {
    }

    public static void clear() {
        MODELS.clear();
        TEXTURE_INFO.clear();
    }

    /** The model for a block of this mod, lit or unlit. Never null; a missing model comes back as a plain box with problems listed. */
    public static Model get(String blockId, boolean lit) {
        return MODELS.computeIfAbsent(blockId + (lit ? "#lit" : ""), key -> load(blockId, lit));
    }

    private static Model load(String blockId, boolean lit) {
        List<String> problems = new ArrayList<>();
        try {
            Identifier modelId = variantModel(blockId, lit, problems);
            if (modelId == null) {
                return fallback(blockId, problems);
            }
            Map<String, String> textures = new HashMap<>();
            JsonArray elements = null;
            Identifier current = modelId;
            for (int depth = 0; current != null && depth < 8; depth++) {
                JsonObject json = readJson(Identifier.fromNamespaceAndPath(current.getNamespace(), "models/" + current.getPath() + ".json"));
                if (json == null) {
                    problems.add("missing model " + current);
                    break;
                }
                if (json.has("textures")) {
                    for (var entry : json.getAsJsonObject("textures").entrySet()) {
                        textures.putIfAbsent(entry.getKey(), entry.getValue().getAsString());
                    }
                }
                if (elements == null && json.has("elements")) {
                    elements = json.getAsJsonArray("elements");
                }
                current = json.has("parent") ? Identifier.parse(json.get("parent").getAsString()) : null;
            }
            if (elements == null) {
                problems.add("no elements in " + modelId);
                return fallback(blockId, problems);
            }
            List<Box> boxes = new ArrayList<>();
            boolean full = false;
            for (JsonElement element : elements) {
                JsonObject box = element.getAsJsonObject();
                float[] from = vector(box.getAsJsonArray("from"));
                float[] to = vector(box.getAsJsonArray("to"));
                Face[] faces = new Face[6];
                JsonObject faceJson = box.getAsJsonObject("faces");
                for (int i = 0; i < 6; i++) {
                    if (faceJson == null || !faceJson.has(FACES[i])) {
                        continue;
                    }
                    JsonObject face = faceJson.getAsJsonObject(FACES[i]);
                    String texture = resolve(face.get("texture").getAsString(), textures);
                    if (texture == null) {
                        problems.add("unresolved texture " + face.get("texture").getAsString() + " in " + modelId);
                        continue;
                    }
                    Identifier parsed = Identifier.parse(texture);
                    Identifier file = Identifier.fromNamespaceAndPath(parsed.getNamespace(), "textures/" + parsed.getPath() + ".png");
                    int[] info = textureInfo(file, problems);
                    float[] uv = face.has("uv") ? vector4(face.getAsJsonArray("uv")) : defaultUv(i, from, to);
                    int rotation = face.has("rotation") ? face.get("rotation").getAsInt() : 0;
                    faces[i] = new Face(file, uv[0], uv[1], uv[2], uv[3], rotation, info[0], info[1]);
                }
                boxes.add(new Box(from, to, faces));
                if (from[0] <= 0 && from[1] <= 0 && from[2] <= 0 && to[0] >= 16 && to[1] >= 16 && to[2] >= 16) {
                    full = true;
                }
            }
            return new Model(List.copyOf(boxes), full && boxes.size() == 1, List.copyOf(problems));
        } catch (Exception error) {
            problems.add(blockId + ": " + error);
            return fallback(blockId, problems);
        }
    }

    private static Identifier variantModel(String blockId, boolean lit, List<String> problems) {
        JsonObject state = readJson(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "blockstates/" + blockId + ".json"));
        if (state == null || !state.has("variants")) {
            problems.add("missing blockstate " + blockId);
            return null;
        }
        JsonObject variants = state.getAsJsonObject("variants");
        String wanted = "lit=" + lit;
        JsonElement chosen = null;
        for (var entry : variants.entrySet()) {
            if (entry.getKey().equals(wanted) || entry.getKey().isEmpty()) {
                chosen = entry.getValue();
                break;
            }
            if (entry.getKey().contains(wanted)) {
                chosen = entry.getValue();
            }
        }
        if (chosen == null && !variants.entrySet().isEmpty()) {
            chosen = variants.entrySet().iterator().next().getValue();
        }
        if (chosen == null) {
            problems.add("no variants for " + blockId);
            return null;
        }
        JsonObject variant = chosen.isJsonArray() ? chosen.getAsJsonArray().get(0).getAsJsonObject() : chosen.getAsJsonObject();
        return Identifier.parse(variant.get("model").getAsString());
    }

    private static Model fallback(String blockId, List<String> problems) {
        Identifier missing = Identifier.withDefaultNamespace("textures/block/iron_block.png");
        Face face = new Face(missing, 0, 0, 16, 16, 0, 1, 1);
        Face[] faces = {face, face, face, face, face, face};
        return new Model(List.of(new Box(new float[]{0, 0, 0}, new float[]{16, 16, 16}, faces)), true, List.copyOf(problems));
    }

    private static String resolve(String reference, Map<String, String> textures) {
        String value = reference;
        for (int i = 0; i < 8 && value != null && value.startsWith("#"); i++) {
            value = textures.get(value.substring(1));
        }
        return value;
    }

    /** Frame count and frame time in ticks, read from the PNG header and the optional .mcmeta file. */
    private static int[] textureInfo(Identifier file, List<String> problems) {
        return TEXTURE_INFO.computeIfAbsent(file, key -> {
            var manager = Minecraft.getInstance().getResourceManager();
            var resource = manager.getResource(key);
            if (resource.isEmpty()) {
                problems.add("missing texture " + key);
                return new int[]{1, 1};
            }
            int frames = 1;
            try (InputStream in = resource.get().open()) {
                byte[] header = in.readNBytes(24);
                int width = readInt(header, 16);
                int height = readInt(header, 20);
                if (width > 0 && height > width && height % width == 0) {
                    frames = height / width;
                }
            } catch (Exception error) {
                problems.add("unreadable texture " + key);
            }
            int frameTime = 1;
            JsonObject meta = readJson(Identifier.fromNamespaceAndPath(key.getNamespace(), key.getPath() + ".mcmeta"));
            if (meta != null && meta.has("animation") && meta.getAsJsonObject("animation").has("frametime")) {
                frameTime = Math.max(1, meta.getAsJsonObject("animation").get("frametime").getAsInt());
            }
            return new int[]{frames, frameTime};
        });
    }

    private static int readInt(byte[] bytes, int offset) {
        if (bytes.length < offset + 4) {
            return 0;
        }
        return ((bytes[offset] & 0xFF) << 24) | ((bytes[offset + 1] & 0xFF) << 16) | ((bytes[offset + 2] & 0xFF) << 8) | (bytes[offset + 3] & 0xFF);
    }

    private static JsonObject readJson(Identifier id) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) {
            return null;
        }
        try (Reader reader = resource.get().openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception error) {
            return null;
        }
    }

    private static float[] vector(JsonArray array) {
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    private static float[] vector4(JsonArray array) {
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat(), array.get(3).getAsFloat()};
    }

    /** The UVs Minecraft picks when a face gives none. */
    private static float[] defaultUv(int face, float[] from, float[] to) {
        return switch (face) {
            case 0 -> new float[]{from[0], 16 - to[2], to[0], 16 - from[2]};
            case 1 -> new float[]{from[0], from[2], to[0], to[2]};
            case 2 -> new float[]{16 - to[0], 16 - to[1], 16 - from[0], 16 - from[1]};
            case 3 -> new float[]{from[0], 16 - to[1], to[0], 16 - from[1]};
            case 4 -> new float[]{from[2], 16 - to[1], to[2], 16 - from[1]};
            default -> new float[]{16 - to[2], 16 - to[1], 16 - from[2], 16 - from[1]};
        };
    }
}
