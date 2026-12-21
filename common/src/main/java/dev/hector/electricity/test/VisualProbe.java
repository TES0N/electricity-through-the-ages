package dev.hector.electricity.test;

import dev.hector.electricity.menu.StationMenu;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.progress.LevelSync;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.GameType;

import java.nio.file.Files;

/**
 * When electricity-visual.flag is present, prepares a joined client for handbook and station screenshots.
 * Does nothing during normal play.
 */
public final class VisualProbe {
    private static boolean watching;
    private static boolean prepared;
    private static int waited;
    private static MinecraftServer server;

    private VisualProbe() {
    }

    public static void onStarted(MinecraftServer startedServer) {
        if (!Files.exists(startedServer.getServerDirectory().resolve("electricity-visual.flag"))) {
            return;
        }
        server = startedServer;
        watching = true;
        prepared = false;
        waited = 0;
    }

    public static void onTick(MinecraftServer ticking) {
        if (!watching || server != ticking) {
            return;
        }
        ServerPlayer player = ticking.getPlayerList().getPlayers().stream()
                .filter(candidate -> candidate.connection != null)
                .findFirst()
                .orElse(null);
        if (player == null) {
            return;
        }
        if (player.gameMode() != GameType.CREATIVE) {
            player.setGameMode(GameType.CREATIVE);
        }
        if (prepared || !Files.exists(server.getServerDirectory().resolve("electricity-visual-station.flag"))) {
            return;
        }
        waited++;
        if (waited < 40) {
            return;
        }
        prepared = true;
        try {
            ServerLevel level = player.level();
            player.setGameMode(GameType.CREATIVE);
            ElectricProgress.add(level, player, 100, "visual-handbook-level");
            LevelSync.send(player);
            BlockPos stationPos = player.blockPosition().offset(0, 0, 2);
            level.setBlock(stationPos, ModContent.BLOCKS.get("voltaic_bench").defaultBlockState(), 3, 0);
            player.teleportTo(stationPos.getX() + 0.5, stationPos.getY(), stationPos.getZ() - 1.5);
            player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, opener) -> new StationMenu(
                            ModMenus.MENUS.get("voltaic_bench"),
                            containerId,
                            inventory,
                            "Voltaic Bench",
                            ModContent.tierOf("voltaic_bench"),
                            "voltaic_bench",
                            ContainerLevelAccess.create(level, stationPos)
                    ),
                    Component.literal("Voltaic Bench")
            ));
            Files.writeString(server.getServerDirectory().resolve("electricity-visual-opened.txt"),
                    "level=" + ElectricProgress.level(player) + "\n");
        } catch (Throwable error) {
            error.printStackTrace();
        }
    }
}
