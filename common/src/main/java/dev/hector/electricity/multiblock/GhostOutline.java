package dev.hector.electricity.multiblock;

import dev.hector.electricity.engine.Structures;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Shows an unfinished multiblock in the world for a few seconds: a small glowing copy of each missing block
 * where it belongs, and a red glowing box around each block that is in the way. They are block display entities
 * tagged etta_ghost, removed after {@link #TICKS} ticks; stray ones from a crash or an unloaded chunk are cleared
 * the next time they load.
 */
public final class GhostOutline {
    public static final int TICKS = 100;
    public static final String TAG = "etta_ghost";
    private static final java.util.List<net.minecraft.world.entity.Display.BlockDisplay> SPAWNED = new java.util.ArrayList<>();
    private static final int MAX_PARTS = 96;
    private static final int CYAN = 0x40E0FF;
    private static final int RED = 0xFF3030;

    private record Shown(ServerLevel level, String tag, long until) {
    }

    private static final Map<BlockPos, Shown> SHOWN = new HashMap<>();
    private static int tick;
    /** The last command error, for tests. */
    public static String lastError = "";
    /** Outline entities summoned by the last show(), for tests. */
    public static int lastSummoned;
    /** Translucent glass shells summoned around missing parts by the last show(), for tests. */
    public static int lastShells;
    private static final String SHELL = "minecraft:light_blue_stained_glass";
    private static final float SHELL_SCALE = 0.94f;

    private GhostOutline() {
    }

    /** What show() found: missing and wrong block counts. */
    public record Result(int missing, int wrong) {
        public String message() {
            if (missing == 0 && wrong == 0) {
                return "";
            }
            List<String> parts = new ArrayList<>();
            if (missing > 0) {
                parts.add(missing + " missing (glowing blue)");
            }
            if (wrong > 0) {
                parts.add(wrong + " wrong (glowing red)");
            }
            return " Outlines show " + String.join(" and ", parts) + " for " + (TICKS / 20) + " seconds.";
        }
    }

    public static Result show(ServerLevel level, BlockPos controller, String controllerId) {
        hide(controller);
        lastSummoned = 0;
        lastShells = 0;
        String tag = TAG + "_" + Long.toHexString(controller.asLong());
        int missing = 0;
        int wrong = 0;
        int placed = 0;
        for (Structures.Part part : Structures.layout(controllerId)) {
            BlockPos pos = controller.offset(part.dx(), part.dy(), part.dz());
            BlockState state = level.getBlockState(pos);
            if (Multiblocks.matches(state, part.blockId())) {
                continue;
            }
            boolean empty = state.isAir() || state.canBeReplaced();
            if (empty) {
                missing++;
            } else {
                wrong++;
            }
            if (placed >= MAX_PARTS) {
                continue;
            }
            placed++;
            String block = part.blockId().contains(":") ? part.blockId() : "electricity_through_the_ages:" + part.blockId();
            if (empty) {
                // A see-through glass cell marks the space, and a small glowing copy inside names the block,
                // so a missing part reads as a hologram instead of a real block.
                if (spawnDisplay(level, pos, SHELL, SHELL_SCALE, -1, tag, false)) {
                    lastShells++;
                }
                summon(level, pos, block, 0.5f, CYAN, tag);
            } else {
                summon(level, pos, "minecraft:red_stained_glass", 1.04f, RED, tag);
            }
        }
        if (placed > 0) {
            SHOWN.put(controller.immutable(), new Shown(level, tag, level.getGameTime() + TICKS));
        }
        return new Result(missing, wrong);
    }

    private static void summon(ServerLevel level, BlockPos pos, String block, float scale, int color, String tag) {
        if (spawnDisplay(level, pos, block, scale, color, tag, true)) {
            lastSummoned++;
            return;
        }
        float offset = (1.0f - scale) / 2.0f;
        String command = String.format(java.util.Locale.ROOT,
                "summon minecraft:block_display %d %d %d {block_state:{id:\"%s\"},"
                        + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                        + "translation:[%.3ff,%.3ff,%.3ff],scale:[%.3ff,%.3ff,%.3ff]},"
                        + "Glowing:1b,glow_color_override:%d,brightness:{sky:15,block:15},Tags:[\"%s\",\"%s\"]}",
                pos.getX(), pos.getY(), pos.getZ(), block, offset, offset, offset, scale, scale, scale, color, TAG, tag);
        run(level, command);
    }

    private static void run(ServerLevel level, String command) {
        MinecraftServer server = level.getServer();
        boolean[] succeeded = {false};
        net.minecraft.commands.CommandSource errors = new net.minecraft.commands.CommandSource() {
            @Override
            public void sendSystemMessage(net.minecraft.network.chat.Component message) {
                if (succeeded[0] == false && command.startsWith("summon") && message.getString().startsWith("Summoned")) {
                    succeeded[0] = true;
                    return;
                }
                if (command.startsWith("summon")) {
                    lastError = message.getString() + " [" + command.substring(0, Math.min(80, command.length())) + "]";
                    dev.hector.electricity.Constants.LOG.warn("Ghost outline command failed: {} ({})", lastError, command);
                }
            }

            @Override
            public boolean acceptsSuccess() {
                return command.startsWith("summon");
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        CommandSourceStack source = server.createCommandSourceStack().withSource(errors).withLevel(level);
        server.getCommands().performPrefixedCommand(source, command);
        if (succeeded[0]) {
            lastSummoned++;
        }
    }

    private static void hide(BlockPos controller) {
        Shown shown = SHOWN.remove(controller);
        if (shown != null) {
            run(shown.level(), "kill @e[type=minecraft:block_display,tag=" + shown.tag() + "]");
        }
    }

    /** Called every server tick by each loader. */
    public static void tick(MinecraftServer server) {
        tick++;
        if (tick % 10 != 0) {
            return;
        }
        Iterator<Map.Entry<BlockPos, Shown>> iterator = SHOWN.entrySet().iterator();
        while (iterator.hasNext()) {
            Shown shown = iterator.next().getValue();
            if (shown.level().getGameTime() >= shown.until() || shown.level().getServer() != server) {
                iterator.remove();
                run(shown.level(), "kill @e[type=minecraft:block_display,tag=" + shown.tag() + "]");
            }
        }
        if (tick % 200 == 0) {
            StringBuilder selector = new StringBuilder("kill @e[type=minecraft:block_display,tag=" + TAG);
            for (Shown shown : SHOWN.values()) {
                selector.append(",tag=!").append(shown.tag());
            }
            selector.append(']');
            for (ServerLevel level : server.getAllLevels()) {
                run(level, selector.toString());
            }
        }
    }

    /** Ghosts still shown, for tests. */
    public static int active() {
        return SHOWN.size();
    }

    private static boolean spawnDisplay(ServerLevel level, BlockPos pos, String block, float scale, int color, String tag, boolean outline) {
        try {
            var id = net.minecraft.resources.Identifier.parse(block);
            var state = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
            var display = new net.minecraft.world.entity.Display.BlockDisplay(net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY, level);
            display.setPos(pos.getX(), pos.getY(), pos.getZ());
            var setter = net.minecraft.world.entity.Display.BlockDisplay.class.getDeclaredMethod("setBlockState", net.minecraft.world.level.block.state.BlockState.class);
            setter.setAccessible(true);
            setter.invoke(display, state);
            display.addTag(TAG);
            display.addTag(tag);
            if (outline) {
                display.setGlowingTag(true);
                setGlowColor(display, color);
            }
            float offset = (1.0f - scale) / 2.0f;
            setTransformation(display, new com.mojang.math.Transformation(
                    new org.joml.Vector3f(offset, offset, offset),
                    new org.joml.Quaternionf(),
                    new org.joml.Vector3f(scale, scale, scale),
                    new org.joml.Quaternionf()));
            boolean added = level.addFreshEntity(display);
            if (added && outline) {
                SPAWNED.add(display);
            }
            lastError = "added=" + added + " alive=" + display.isAlive() + " removed=" + display.isRemoved();
            return added;
        } catch (ReflectiveOperationException | RuntimeException error) {
            lastError = String.valueOf(error);
            return false;
        }
    }

    private static void setTransformation(net.minecraft.world.entity.Display display, com.mojang.math.Transformation transformation) throws ReflectiveOperationException {
        var method = net.minecraft.world.entity.Display.class.getDeclaredMethod("setTransformation", com.mojang.math.Transformation.class);
        method.setAccessible(true);
        method.invoke(display, transformation);
    }

    private static void setGlowColor(net.minecraft.world.entity.Display display, int color) {
        try {
            var method = net.minecraft.world.entity.Display.class.getDeclaredMethod("setGlowColorOverride", int.class);
            method.setAccessible(true);
            method.invoke(display, color);
        } catch (ReflectiveOperationException ignored) {
        }
    }

    /** Displays spawned for outlines that are still in the level, including chunks the entity query skips. */
    public static java.util.List<net.minecraft.world.entity.Display.BlockDisplay> spawnedGhosts(ServerLevel level) {
        java.util.List<net.minecraft.world.entity.Display.BlockDisplay> found = new java.util.ArrayList<>();
        SPAWNED.removeIf(display -> display.isRemoved() || !display.isAlive());
        for (var display : SPAWNED) {
            if (display.level() == level && !display.isRemoved() && display.isAlive()
                    && display.entityTags().contains(TAG) && storedInLevel(level, display)) {
                found.add(display);
            }
        }
        return found;
    }

    private static boolean storedInLevel(ServerLevel level, net.minecraft.world.entity.Entity entity) {
        try {
            var managerField = net.minecraft.server.level.ServerLevel.class.getDeclaredField("entityManager");
            managerField.setAccessible(true);
            Object manager = managerField.get(level);
            var storageField = manager.getClass().getDeclaredField("sectionStorage");
            storageField.setAccessible(true);
            Object storage = storageField.get(manager);
            var sectionsField = storage.getClass().getDeclaredField("sections");
            sectionsField.setAccessible(true);
            var sections = (java.util.Map<?, ?>) sectionsField.get(storage);
            for (Object section : sections.values()) {
                var getEntities = section.getClass().getMethod("getEntities");
                Object stream = getEntities.invoke(section);
                boolean present = ((java.util.stream.Stream<?>) stream).anyMatch(candidate -> candidate == entity);
                if (present) {
                    return true;
                }
            }
        } catch (ReflectiveOperationException error) {
            return false;
        }
        return false;
    }
}
