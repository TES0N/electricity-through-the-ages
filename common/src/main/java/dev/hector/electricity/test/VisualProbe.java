package dev.hector.electricity.test;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.menu.StationMenu;
import dev.hector.electricity.multiblock.Multiblocks;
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
import net.minecraft.world.level.block.Blocks;

import java.nio.file.Files;
import java.nio.file.Path;
/**
 * When electricity-visual.flag is present, prepares a joined client for handbook and station screenshots.
 * Does nothing during normal play.
 */
public final class VisualProbe {
    private static boolean watching;
    private static boolean prepared;
    private static boolean worldPrepared;
    private static int waited;
    private static MinecraftServer server;

    private VisualProbe() {
    }

    public static void onStarted(MinecraftServer startedServer) {
        if (!Files.exists(startedServer.getServerDirectory().resolve("electricity-visual.flag"))
                && !Files.exists(startedServer.getServerDirectory().resolve("electricity-visual-gallery.flag"))) {
            return;
        }
        server = startedServer;
        watching = true;
        prepared = false;
        worldPrepared = false;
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
        if (Files.exists(server.getServerDirectory().resolve("electricity-visual-gallery.flag"))) {
            tickGallery(player);
            return;
        }
        if (Files.exists(server.getServerDirectory().resolve("electricity-visual-world.flag"))) {
            tickWorld(player);
            return;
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

    private static void tickWorld(ServerPlayer player) {
        if (worldPrepared) {
            keepRunning(player.level());
            waited++;
            if (waited == 180) {
                player.closeContainer();
                player.teleportTo(player.level(), 8.5, 81.0, -12.0, java.util.Set.of(), 0.0f, -12.0f, true);
                try {
                    Files.writeString(server.getServerDirectory().resolve("electricity-visual-world.txt"),
                            "wind-view x=" + player.getX() + " y=" + player.getY() + " z=" + player.getZ() + "\n");
                } catch (Exception ignored) {
                }
            }
            return;
        }
        waited++;
        if (waited < 30) {
            return;
        }
        worldPrepared = true;
        try {
            ServerLevel level = player.level();
            ElectricProgress.add(level, player, 100, "visual-world-level");
            LevelSync.send(player);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            var clocks = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK);
            level.clockManager().setTotalTicks(clocks.getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD), 6000L);
            // Earlier probe runs left wire grids and machines floating above this platform.
            clearSky(level, -24, 70, -24, 90, 120, 48);
            BlockPos steam = new BlockPos(0, 80, 0);
            BlockPos hub = new BlockPos(8, 86, 0);
            clear(level, steam.offset(-5, -1, -6), steam.offset(6, 5, 5));
            clear(level, hub.offset(-6, -6, -14), hub.offset(6, 6, 4));
            Multiblocks.assemble(level, steam, "steam_turbine");
            if (level.getBlockEntity(steam) instanceof ElectricalBlockEntity turbine) {
                turbine.addFuel(2400);
                turbine.solveNow(level);
            }
            Multiblocks.assemble(level, hub, "modern_wind_turbine");
            if (level.getBlockEntity(hub) instanceof ElectricalBlockEntity wind) {
                wind.solveNow(level);
            }
            place(level, steam.offset(-3, 0, 0), "steam_dynamo");
            place(level, steam.offset(-3, 0, 1), "silicon_solar_panel");
            place(level, steam.offset(-3, 0, 2), "dc_cable");
            place(level, steam.offset(4, 0, 0), "diesel_generator");
            player.teleportTo(steam.getX() + 1.5, steam.getY(), steam.getZ() - 3.5);
            player.setYRot(0.0f);
            player.setXRot(10.0f);
            Files.writeString(server.getServerDirectory().resolve("electricity-visual-world.txt"),
                    "steam=" + steam.getX() + "," + steam.getY() + "," + steam.getZ()
                            + " hub=" + hub.getX() + "," + hub.getY() + "," + hub.getZ()
                            + " formed=" + Multiblocks.isFormed(level, steam, "steam_turbine")
                            + " wind=" + Multiblocks.isFormed(level, hub, "modern_wind_turbine") + "\n");
        } catch (Throwable error) {
            error.printStackTrace();
        }
    }

    private static final Path GALLERY_SYNC = Path.of("/tmp/eta-gallery");
    private static final String[] GALLERY_CAMERAS = {
            "items", "blocks-near", "blocks-mid", "blocks-far",
            "cables", "cables-close", "machines", "multiblocks", "station"
    };
    private static boolean galleryBuilt;
    private static int galleryWait;
    private static int galleryStep;
    private static String galleryWaiting;

    private static void tickGallery(ServerPlayer player) {
        galleryWait++;
        ServerLevel level = player.level();
        if (!galleryBuilt) {
            if (galleryWait < 20) {
                return;
            }
            galleryBuilt = true;
            buildGallery(level, player);
            try {
                Files.createDirectories(GALLERY_SYNC);
                Files.deleteIfExists(GALLERY_SYNC.resolve("ack.txt"));
                Files.deleteIfExists(GALLERY_SYNC.resolve("camera.txt"));
            } catch (Exception ignored) {
            }
            return;
        }
        if (!galleryClientReady()) {
            return;
        }
        if (galleryWaiting != null) {
            if (galleryAcked(galleryWaiting)) {
                galleryWaiting = null;
                galleryStep++;
            }
            return;
        }
        if (galleryStep >= GALLERY_CAMERAS.length) {
            if (galleryStep == GALLERY_CAMERAS.length) {
                player.closeContainer();
                publishGallery("screens");
                galleryWaiting = "screens";
                galleryStep++;
            }
            return;
        }
        String camera = GALLERY_CAMERAS[galleryStep];
        switch (camera) {
            case "items" -> look(player, 58.0, 83.2, 53.5, 180.0f, 4.0f);
            case "blocks-near" -> look(player, 58.0, 82.5, 50.0, 0.0f, 18.0f);
            case "blocks-mid" -> look(player, 58.0, 82.5, 56.0, 0.0f, 18.0f);
            case "blocks-far" -> look(player, 58.0, 82.5, 62.0, 0.0f, 18.0f);
            case "cables" -> look(player, 56.5, 81.6, 66.4, 0.0f, 22.0f);
            case "cables-close" -> look(player, 56.0, 81.4, 67.4, 0.0f, 16.0f);
            case "machines" -> {
                keepGalleryRunning(level);
                look(player, 56.0, 82.0, 78.5, 0.0f, 16.0f);
            }
            case "multiblocks" -> {
                keepGalleryRunning(level);
                look(player, 62.0, 84.0, 84.0, 30.0f, 12.0f);
            }
            case "station" -> {
                BlockPos stationPos = new BlockPos(50, 80, 74);
                look(player, 50.5, 81.0, 72.2, 0.0f, 18.0f);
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
            }
            default -> {
            }
        }
        publishGallery(camera);
        galleryWaiting = camera;
    }

    private static void publishGallery(String camera) {
        try {
            Files.createDirectories(GALLERY_SYNC);
            Files.writeString(GALLERY_SYNC.resolve("camera.txt"), camera + "\n");
        } catch (Exception ignored) {
        }
    }

    private static boolean galleryClientReady() {
        try {
            return Files.exists(GALLERY_SYNC.resolve("ready.txt"));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean galleryAcked(String camera) {
        try {
            Path ack = GALLERY_SYNC.resolve("ack.txt");
            return Files.exists(ack) && Files.readString(ack).trim().equals(camera);
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void look(ServerPlayer player, double x, double y, double z, float yaw, float pitch) {
        player.closeContainer();
        player.teleportTo(player.level(), x, y, z, java.util.Set.of(), yaw, pitch, true);
    }

    private static void buildGallery(ServerLevel level, ServerPlayer player) {
        try {
            player.setGameMode(GameType.CREATIVE);
            ElectricProgress.add(level, player, 100, "visual-gallery-level");
            LevelSync.send(player);
            level.getServer().setWeatherParameters(6000, 0, false, false);
            var clocks = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK);
            level.clockManager().setTotalTicks(clocks.getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD), 6000L);
            clearSky(level, 44, 78, 42, 78, 100, 96);
            for (int x = 44; x <= 78; x++) {
                for (int z = 42; z <= 96; z++) {
                    level.setBlock(new BlockPos(x, 79, z), Blocks.SMOOTH_STONE.defaultBlockState(), 3, 0);
                }
            }
            for (int x = 46; x <= 70; x++) {
                for (int y = 80; y <= 90; y++) {
                    level.setBlock(new BlockPos(x, y, 46), Blocks.SMOOTH_STONE.defaultBlockState(), 3, 0);
                }
            }
            int index = 0;
            for (String id : ModContent.TAB_ORDER) {
                var item = ModContent.ITEMS.get(id);
                if (item == null) {
                    continue;
                }
                int column = index % 12;
                int row = index / 12;
                BlockPos framePos = new BlockPos(47 + column * 2, 89 - row, 47);
                var frame = new net.minecraft.world.entity.decoration.GlowItemFrame(level, framePos, net.minecraft.core.Direction.SOUTH);
                frame.setItem(new net.minecraft.world.item.ItemStack(item), false);
                level.addFreshEntity(frame);
                index++;
            }
            int blockIndex = 0;
            for (String id : ModContent.BLOCK_IDS) {
                if (dev.hector.electricity.cable.CablePorts.isLegacyCable(id)) {
                    continue;
                }
                int column = blockIndex % 10;
                int row = blockIndex / 10;
                place(level, new BlockPos(48 + column * 2, 80, 52 + row * 2), id);
                blockIndex++;
            }
            placeCableRun(level, new BlockPos(48, 80, 70), "dc_cable", 4, true);
            placeCableRun(level, new BlockPos(54, 80, 70), "ac_single_phase_cable", 4, false);
            placeCableRun(level, new BlockPos(60, 80, 70), "ac_three_phase_cable", 4, false);
            place(level, new BlockPos(66, 80, 70), "dc_cable");
            place(level, new BlockPos(67, 80, 70), "ac_three_phase_cable");
            place(level, new BlockPos(48, 80, 72), "voltaic_pile");
            place(level, new BlockPos(49, 80, 72), "dc_cable");
            place(level, new BlockPos(50, 80, 72), "arc_lamp");
            place(level, new BlockPos(50, 80, 74), "voltaic_bench");
            place(level, new BlockPos(52, 80, 76), "steam_dynamo");
            place(level, new BlockPos(54, 80, 76), "alternator");
            place(level, new BlockPos(56, 80, 76), "lead_acid_battery");
            place(level, new BlockPos(58, 80, 76), "silicon_solar_panel");
            place(level, new BlockPos(60, 80, 76), "step_down_transformer");
            place(level, new BlockPos(62, 80, 76), "rectifier");
            place(level, new BlockPos(52, 80, 80), "steam_dynamo");
            place(level, new BlockPos(54, 80, 80), "alternator");
            place(level, new BlockPos(56, 80, 80), "electric_furnace");
            place(level, new BlockPos(58, 80, 80), "dc_motor");
            light(level, new BlockPos(52, 80, 80));
            light(level, new BlockPos(54, 80, 80));
            Multiblocks.assemble(level, new BlockPos(52, 80, 86), "steam_turbine");
            Multiblocks.assemble(level, new BlockPos(60, 80, 86), "diesel_generator");
            Multiblocks.assemble(level, new BlockPos(68, 88, 86), "modern_wind_turbine");
            light(level, new BlockPos(52, 80, 86));
            light(level, new BlockPos(60, 80, 86));
            light(level, new BlockPos(68, 88, 86));
            Files.writeString(server.getServerDirectory().resolve("electricity-visual-gallery.txt"),
                    "items=" + index + " blocks=" + blockIndex + "\n");
        } catch (Throwable error) {
            error.printStackTrace();
        }
    }

    private static void placeCableRun(ServerLevel level, BlockPos start, String id, int length, boolean branch) {
        for (int i = 0; i < length; i++) {
            place(level, start.east(i), id);
        }
        if (branch) {
            place(level, start.east(1).south(), id);
            place(level, start.east(2).north(), id);
        }
        dev.hector.electricity.block.CableBlock.refreshAround(level, start.east(1));
    }

    private static void light(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ElectricalBlockEntity machine) {
            machine.addFuel(2400);
            machine.solveNow(level);
        }
        var state = level.getBlockState(pos);
        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
            level.setBlock(pos, state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true), 3, 0);
        }
    }

    private static void keepGalleryRunning(ServerLevel level) {
        light(level, new BlockPos(52, 80, 80));
        light(level, new BlockPos(54, 80, 80));
        light(level, new BlockPos(52, 80, 86));
        light(level, new BlockPos(60, 80, 86));
        light(level, new BlockPos(68, 88, 86));
    }

    private static void keepRunning(ServerLevel level) {
        BlockPos steam = new BlockPos(0, 80, 0);
        if (level.getBlockEntity(steam) instanceof ElectricalBlockEntity turbine && turbine.fuelTicks() < 200) {
            turbine.addFuel(2400);
        }
        if (level.getGameTime() % 20 == 0 && level.getBlockEntity(steam) instanceof ElectricalBlockEntity turbine) {
            turbine.solveNow(level);
        }
        BlockPos hub = new BlockPos(8, 86, 0);
        if (level.getGameTime() % 20 == 0 && level.getBlockEntity(hub) instanceof ElectricalBlockEntity wind) {
            wind.solveNow(level);
        }
    }

    private static void clearSky(ServerLevel level, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3, 0);
                }
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos from, BlockPos to) {
        for (int x = from.getX(); x <= to.getX(); x++) {
            for (int y = from.getY(); y <= to.getY(); y++) {
                for (int z = from.getZ(); z <= to.getZ(); z++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3, 0);
                }
            }
        }
        for (int x = from.getX(); x <= to.getX(); x++) {
            for (int z = from.getZ(); z <= to.getZ(); z++) {
                level.setBlock(new BlockPos(x, from.getY(), z), Blocks.SMOOTH_STONE.defaultBlockState(), 3, 0);
            }
        }
    }

    private static void place(ServerLevel level, BlockPos pos, String id) {
        level.setBlock(pos, ModContent.BLOCKS.get(id).defaultBlockState(), 3, 0);
    }
}
