package dev.hector.electricity.progress;

import dev.hector.electricity.Constants;
import dev.hector.electricity.engine.ElectricityLevel;
import dev.hector.electricity.engine.Tier;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ElectricProgress {
    private ElectricProgress() {
    }

    public static boolean canUse(ServerPlayer player, Tier tier) {
        return ElectricityLevel.canUse(tier, level(player));
    }

    public static int level(ServerPlayer player) {
        return ElectricityLevel.levelForPoints(data(player.level()).points(player.getUUID()));
    }

    public static void add(ServerLevel level, ServerPlayer player, int points, String milestone) {
        ProgressData data = data(level);
        int before = ElectricityLevel.levelForPoints(data.points(player.getUUID()));
        data.add(player.getUUID(), points, milestone);
        int after = ElectricityLevel.levelForPoints(data.points(player.getUUID()));
        if (player.connection != null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "Electricity level " + after
            ), true);
        }
        if (after != before) {
            LevelSync.send(player);
        }
    }

    public static void addRunning(ServerLevel level, ServerPlayer player) {
        ProgressData data = data(level);
        int before = ElectricityLevel.levelForPoints(data.points(player.getUUID()));
        data.addRunning(player.getUUID(), level.getGameTime());
        if (ElectricityLevel.levelForPoints(data.points(player.getUUID())) != before) {
            LevelSync.send(player);
        }
    }

    private static ProgressData data(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(ProgressData.TYPE);
    }

    public static final class ProgressData extends SavedData {
        public static final SavedDataType<ProgressData> TYPE = new SavedDataType<>(
                Identifier.fromNamespaceAndPath(Constants.MOD_ID, "electricity_progress"),
                ProgressData::new,
                ProgressData.codec(),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE
        );

        private final Map<UUID, Integer> points = new HashMap<>();
        private final Map<UUID, Set<String>> milestones = new HashMap<>();
        private final Map<UUID, Integer> hourPoints = new HashMap<>();
        private final Map<UUID, Long> hourStart = new HashMap<>();

        public ProgressData() {
        }

        public int points(UUID id) {
            return points.getOrDefault(id, 0);
        }

        public void add(UUID id, int amount, String milestone) {
            int bonus = 0;
            if (milestone != null) {
                Set<String> seen = milestones.computeIfAbsent(id, key -> new HashSet<>());
                if (seen.add(milestone)) {
                    bonus = 8;
                }
            }
            points.put(id, points(id) + amount + bonus);
            setDirty();
        }

        public void addRunning(UUID id, long gameTime) {
            long start = hourStart.getOrDefault(id, gameTime);
            if (gameTime - start > 72000) {
                hourStart.put(id, gameTime);
                hourPoints.put(id, 0);
            }
            int earned = hourPoints.getOrDefault(id, 0);
            if (earned >= ElectricityLevel.RUNNING_POINTS_PER_HOUR_CAP) {
                return;
            }
            hourPoints.put(id, earned + 1);
            points.put(id, points(id) + 1);
            setDirty();
        }

        private static com.mojang.serialization.Codec<ProgressData> codec() {
            return com.mojang.serialization.Codec.unboundedMap(
                    com.mojang.serialization.Codec.STRING,
                    com.mojang.serialization.Codec.INT
            ).xmap(map -> {
                ProgressData data = new ProgressData();
                map.forEach((key, value) -> data.points.put(UUID.fromString(key), value));
                return data;
            }, data -> {
                Map<String, Integer> map = new HashMap<>();
                data.points.forEach((key, value) -> map.put(key.toString(), value));
                return map;
            });
        }
    }
}
