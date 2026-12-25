package dev.hector.electricity.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The one definition of every multiblock. The structure checker in the game and the 3D build guides in the
 * handbook both read these layouts, so the guide always shows exactly what the checker accepts.
 * Offsets are world directions from the controller: +x is east, +y is up, +z is south.
 */
public final class Structures {
    private Structures() {
    }

    public record Part(int dx, int dy, int dz, String blockId) {
    }

    /** One build step: the blocks to place, with a short instruction. */
    public record Step(String title, String text, List<Part> parts) {
    }

    /**
     * A multiblock guide. {@code controllers} lists every controller that uses this frame; the first one is shown
     * by default. {@code parts} is the full structure including the controller at 0 0 0.
     */
    public record Guide(String id, String title, List<String> controllers, List<Part> parts, List<Step> steps,
                        List<String> notes, String requirement) {
        public List<Part> layout() {
            return parts.stream().filter(part -> !(part.dx() == 0 && part.dy() == 0 && part.dz() == 0)).toList();
        }

        public int width() {
            return span(0);
        }

        public int height() {
            return span(1);
        }

        public int depth() {
            return span(2);
        }

        private int span(int axis) {
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            for (Part part : parts) {
                int value = axis == 0 ? part.dx() : axis == 1 ? part.dy() : part.dz();
                min = Math.min(min, value);
                max = Math.max(max, value);
            }
            return max - min + 1;
        }

        /** Block id to count, in the order the blocks are first placed. The controller counts as one block. */
        public Map<String, Integer> billOfMaterials() {
            Map<String, Integer> bill = new LinkedHashMap<>();
            for (Step step : steps) {
                for (Part part : step.parts()) {
                    bill.merge(part.blockId(), 1, Integer::sum);
                }
            }
            return bill;
        }
    }

    public static final String CONTROLLER = "controller";

    private static final List<Part> STEAM = List.of(
            new Part(-1, 0, 0, "boiler_firebox"),
            new Part(1, 0, 0, "boiler_firebox"),
            new Part(-1, 0, 1, "steel_machine_casing"),
            new Part(0, 0, 1, "copper_coil_block"),
            new Part(1, 0, 1, "steel_machine_casing"),
            new Part(-1, 1, 0, "exhaust_stack"),
            new Part(0, 1, 0, "copper_coil_block"),
            new Part(1, 1, 0, "exhaust_stack"),
            new Part(-1, 1, 1, "steel_machine_casing"),
            new Part(0, 1, 1, "copper_coil_block"),
            new Part(1, 1, 1, "steel_machine_casing")
    );

    private static final List<Part> COMBUSTION = List.of(
            new Part(-1, 0, 0, "radiator_vent"),
            new Part(1, 0, 0, "radiator_vent"),
            new Part(-1, 0, 1, "steel_machine_casing"),
            new Part(0, 0, 1, "engine_block"),
            new Part(1, 0, 1, "steel_machine_casing"),
            new Part(-1, 1, 0, "exhaust_pipe"),
            new Part(0, 1, 0, "copper_coil_block"),
            new Part(1, 1, 0, "exhaust_pipe"),
            new Part(-1, 1, 1, "steel_machine_casing"),
            new Part(0, 1, 1, "copper_coil_block"),
            new Part(1, 1, 1, "steel_machine_casing")
    );

    private static final List<Part> WIND = List.of(
            new Part(0, -1, 0, "steel_tower_post"),
            new Part(0, -2, 0, "steel_tower_post"),
            new Part(0, -3, 0, "steel_tower_post"),
            new Part(0, -4, 0, "steel_tower_post"),
            new Part(0, -5, 0, "steel_tower_post")
    );

    public static final List<String> COMBUSTION_CONTROLLERS = List.of(
            "diesel_generator", "gas_engine_generator", "modern_combustion_generator", "modern_gas_generator");

    public static final List<Guide> GUIDES = List.of(
            guide("steam_turbine", "Steam Turbine", List.of("steam_turbine"), STEAM, List.of(
                    "Burns fuel in the two fireboxes and turns the steam into three-phase AC.",
                    "The front row faces north: firebox, turbine, firebox. The second row goes behind it, on the south side.",
                    "Feed fuel into the turbine. See Generator fuel."
            ), ""),
            guide("combustion_generator", "Combustion Generator", COMBUSTION_CONTROLLERS, COMBUSTION, List.of(
                    "Diesel, gas-engine, modern combustion, and modern gas generators share this frame. Only the controller changes.",
                    "The front row faces north: radiator vent, controller, radiator vent. The engine block row goes behind it, on the south side.",
                    "The controller burns fuel only after the frame is assembled."
            ), ""),
            guide("modern_wind_turbine", "Industrial Wind Turbine", List.of("modern_wind_turbine"), WIND, List.of(
                    "A tower of five steel posts with the turbine hub on top.",
                    "Output rises with altitude, so build it high."
            ), "The hub needs clear sky above it.")
    );

    public static boolean isController(String blockId) {
        return guideForController(blockId) != null;
    }

    /** The layout the structure checker uses, without the controller itself. Empty for anything that is not a controller. */
    public static List<Part> layout(String controllerId) {
        Guide guide = guideForController(controllerId);
        return guide == null ? List.of() : guide.layout();
    }

    public static Guide guideForController(String controllerId) {
        for (Guide guide : GUIDES) {
            if (guide.controllers().contains(controllerId)) {
                return guide;
            }
        }
        return null;
    }

    /** The guide a block belongs to, as controller or as part. Null when the block is in no multiblock. */
    public static Guide guideFor(String blockId) {
        Guide guide = guideForController(blockId);
        if (guide != null) {
            return guide;
        }
        for (Guide candidate : GUIDES) {
            for (Part part : candidate.parts()) {
                if (part.blockId().equals(blockId)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    public static Guide guide(String id) {
        for (Guide guide : GUIDES) {
            if (guide.id().equals(id)) {
                return guide;
            }
        }
        return null;
    }

    /** Names of every multiblock that uses this block, for tooltips. */
    public static List<String> usedIn(String blockId) {
        List<String> names = new ArrayList<>();
        for (Guide guide : GUIDES) {
            if (guide.controllers().contains(blockId) || guide.parts().stream().anyMatch(part -> part.blockId().equals(blockId))) {
                names.add(guide.title());
            }
        }
        return names;
    }

    /** What a block does in its structure, for labels in the build guide. */
    public static String role(String blockId) {
        return switch (blockId) {
            case "steam_turbine" -> "Controller. Takes fuel and makes three-phase AC.";
            case "diesel_generator", "gas_engine_generator", "modern_combustion_generator", "modern_gas_generator" ->
                    "Controller. Takes fuel and makes three-phase AC.";
            case "modern_wind_turbine" -> "Hub and controller. Needs clear sky.";
            case "boiler_firebox" -> "Heats the boiler. One on each side of the turbine.";
            case "exhaust_stack" -> "Lets the smoke out, above each firebox.";
            case "steel_machine_casing" -> "Frame corner. Four go in the back row.";
            case "copper_coil_block" -> "Generator coil. Sits in the middle column.";
            case "radiator_vent" -> "Cools the engine. One on each side of the controller.";
            case "engine_block" -> "Engine, directly behind the controller.";
            case "exhaust_pipe" -> "Exhaust, above each radiator vent.";
            case "steel_tower_post" -> "Tower section. Five in a straight column.";
            default -> "";
        };
    }

    /** One-letter code for the flat diagram. */
    public static char letter(String blockId) {
        return switch (blockId) {
            case "boiler_firebox" -> 'F';
            case "radiator_vent" -> 'R';
            case "steel_machine_casing" -> 'S';
            case "copper_coil_block" -> 'K';
            case "exhaust_stack" -> 'E';
            case "engine_block" -> 'E';
            case "exhaust_pipe", "steel_tower_post" -> 'P';
            case "modern_wind_turbine" -> 'H';
            case "steam_turbine" -> 'C';
            default -> 'D';
        };
    }

    /** Flat top-down rows, bottom layer first and the front (north) row first in each layer. */
    public static List<String> diagram(Guide guide) {
        TreeMap<Integer, TreeMap<Integer, TreeMap<Integer, Character>>> layers = new TreeMap<>();
        for (Part part : guide.parts()) {
            layers.computeIfAbsent(part.dy(), y -> new TreeMap<>())
                    .computeIfAbsent(part.dz(), z -> new TreeMap<>())
                    .put(part.dx(), letter(part.blockId()));
        }
        List<String> rows = new ArrayList<>();
        for (var layer : layers.values()) {
            for (var row : layer.values()) {
                StringBuilder text = new StringBuilder();
                for (char code : row.values()) {
                    text.append(code);
                }
                rows.add(text.toString());
            }
        }
        return rows;
    }

    /** "Boiler Firebox" becomes "Boiler Fireboxes" when there is more than one. */
    public static String plural(String name, int count) {
        if (count == 1) {
            return name;
        }
        return name.endsWith("x") || name.endsWith("s") ? name + "es" : name + "s";
    }

    public static String pretty(String id) {
        String[] bits = id.split("_");
        StringBuilder text = new StringBuilder();
        for (String bit : bits) {
            if (bit.isEmpty()) {
                continue;
            }
            if (!text.isEmpty()) {
                text.append(' ');
            }
            text.append(Character.toUpperCase(bit.charAt(0))).append(bit.substring(1));
        }
        return text.toString();
    }

    private static Guide guide(String id, String title, List<String> controllers, List<Part> layout, List<String> notes, String requirement) {
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(0, 0, 0, controllers.getFirst()));
        parts.addAll(layout);
        return new Guide(id, title, List.copyOf(controllers), List.copyOf(parts), steps(parts), List.copyOf(notes), requirement);
    }

    /**
     * Build steps, one per layer from the bottom up. Layers that are a single block of the same kind, such as a
     * tower, merge into one step.
     */
    static List<Step> steps(List<Part> parts) {
        TreeMap<Integer, List<Part>> layers = new TreeMap<>();
        for (Part part : parts) {
            layers.computeIfAbsent(part.dy(), y -> new ArrayList<>()).add(part);
        }
        List<List<Part>> groups = new ArrayList<>();
        for (List<Part> layer : layers.values()) {
            List<Part> last = groups.isEmpty() ? null : groups.getLast();
            boolean column = layer.size() == 1 && last != null
                    && last.stream().allMatch(part -> part.blockId().equals(layer.getFirst().blockId())
                    && part.dx() == layer.getFirst().dx() && part.dz() == layer.getFirst().dz());
            if (column) {
                last.add(layer.getFirst());
            } else {
                groups.add(new ArrayList<>(layer));
            }
        }
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            List<Part> group = groups.get(i);
            // Front row (north) first, then west to east, so blocks drop in the order a player would place them.
            group.sort((a, b) -> a.dy() != b.dy() ? Integer.compare(a.dy(), b.dy())
                    : a.dz() != b.dz() ? Integer.compare(a.dz(), b.dz()) : Integer.compare(a.dx(), b.dx()));
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (Part part : group) {
                counts.merge(part.blockId(), 1, Integer::sum);
            }
            StringBuilder text = new StringBuilder("Place ");
            int n = 0;
            for (var entry : counts.entrySet()) {
                if (n > 0) {
                    text.append(n == counts.size() - 1 ? " and " : ", ");
                }
                text.append(entry.getValue()).append(' ').append(plural(pretty(entry.getKey()), entry.getValue()));
                n++;
            }
            text.append('.');
            boolean stacked = group.stream().map(Part::dy).distinct().count() > 1;
            String title = stacked ? "Stack the column" : (i == 0 ? "Bottom layer" : i == groups.size() - 1 ? "Top layer" : "Layer " + (i + 1));
            steps.add(new Step(title, text.toString(), List.copyOf(group)));
        }
        return List.copyOf(steps);
    }
}
