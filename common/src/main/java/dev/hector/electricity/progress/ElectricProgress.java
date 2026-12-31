package dev.hector.electricity.progress;

import dev.hector.electricity.Constants;
import dev.hector.electricity.engine.ElectricityLevel;
import dev.hector.electricity.engine.ProgressLedger;
import dev.hector.electricity.engine.Tier;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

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
        points = dev.hector.electricity.engine.Tuning.points(points);
        ProgressData data = data(level);
        int before = level(player);
        data.ledger.add(player.getUUID(), points, milestone);
        data.setDirty();
        announce(player, before);
    }

    /** Points for something that counts only the first time, such as placing a kind of block. */
    public static void addOnce(ServerLevel level, ServerPlayer player, int points, String milestone) {
        points = dev.hector.electricity.engine.Tuning.points(points);
        ProgressData data = data(level);
        int before = level(player);
        if (data.ledger.addOnce(player.getUUID(), points, milestone)) {
            data.setDirty();
            announce(player, before);
        }
    }

    private static void announce(ServerPlayer player, int before) {
        int after = level(player);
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
        int before = level(player);
        if (data.ledger.addRunning(player.getUUID(), level.getGameTime())) {
            data.setDirty();
            if (level(player) != before) {
                LevelSync.send(player);
            }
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

        private final ProgressLedger ledger;

        public ProgressData() {
            this(new ProgressLedger());
        }

        private ProgressData(ProgressLedger ledger) {
            this.ledger = ledger;
        }

        public int points(UUID id) {
            return ledger.points(id);
        }

        private static com.mojang.serialization.Codec<ProgressData> codec() {
            return com.mojang.serialization.Codec.unboundedMap(
                    com.mojang.serialization.Codec.STRING,
                    com.mojang.serialization.Codec.INT
            ).xmap(map -> new ProgressData(ProgressLedger.fromMap(map)), data -> data.ledger.toMap());
        }
    }
}
