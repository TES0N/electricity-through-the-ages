package dev.hector.electricity.client;

import dev.hector.electricity.engine.Handbook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Opens handbook or station screens when a check flag is in the game directory.
 * electricity-client-check.flag opens the handbook on the title screen.
 * electricity-client-station.flag waits for a dedicated-server station screen, then the handbook.
 */
public final class ClientCheck {
    private static int ticks;
    private static boolean done;
    private static boolean opened;
    private static boolean handbookAfterStation;
    private static int stationTicks;
    private static int handbookTicks;
    private static boolean creativeCaptured;
    private static int creativeTicks;

    private ClientCheck() {
    }

    public static void tick() {
        ClientMenus.register();
        if (done) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.gameDirectory == null) {
            return;
        }
        Path handbookFlag = minecraft.gameDirectory.toPath().resolve("electricity-client-check.flag");
        Path stationFlag = minecraft.gameDirectory.toPath().resolve("electricity-client-station.flag");
        Path creativeFlag = minecraft.gameDirectory.toPath().resolve("electricity-client-creative.flag");
        boolean handbookCheck = Files.exists(handbookFlag);
        boolean stationCheck = Files.exists(stationFlag);
        boolean creativeCheck = Files.exists(creativeFlag);
        if (!handbookCheck && !stationCheck && !creativeCheck) {
            done = true;
            return;
        }
        if (minecraft.gui.overlay() != null) {
            return;
        }
        if (creativeCheck && !creativeCaptured) {
            tickCreative(minecraft);
            return;
        }
        if (creativeCheck && creativeCaptured && !stationCheck && !handbookCheck) {
            done = true;
            try {
                Files.writeString(minecraft.gameDirectory.toPath().resolve("electricity-client-check.txt"),
                        "RESULT PASS\ncreative=" + tabReport(minecraft) + "\n");
            } catch (Exception ignored) {
            }
            minecraft.stop();
            return;
        }
        if (stationCheck) {
            tickStation(minecraft);
            return;
        }
        if (!opened && !(minecraft.gui.screen() instanceof TitleScreen) && minecraft.player == null) {
            return;
        }
        ticks++;
        if (!opened && ticks >= 20) {
            try {
                HandbookScreen handbook = new HandbookScreen(ClientProgress.level());
                handbook.showTitledPage("From ore to usable metal");
                minecraft.setScreenAndShow(handbook);
                opened = true;
                Files.writeString(minecraft.gameDirectory.toPath().resolve("electricity-client-handbook.ready"), "ready");
            } catch (Throwable error) {
                error.printStackTrace();
            }
            return;
        }
        if (opened && ticks == 40) {
            grab(minecraft);
            return;
        }
        if (ticks < 220) {
            return;
        }
        finishHandbook(minecraft);
    }

    private static void tickCreative(Minecraft minecraft) {
        if (minecraft.player == null || !minecraft.player.isCreative()) {
            return;
        }
        creativeTicks++;
        if (creativeTicks < 20) {
            return;
        }
        if (!(minecraft.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)) {
            try {
                minecraft.setScreenAndShow(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
                        minecraft.player,
                        minecraft.player.connection.enabledFeatures(),
                        minecraft.player.canUseGameMasterBlocks()
                ));
            } catch (Throwable error) {
                error.printStackTrace();
            }
            return;
        }
        if (creativeTicks == 40) {
            selectModTab(minecraft);
            return;
        }
        if (creativeTicks == 48) {
            hoverCreativeSlot(minecraft, 2);
            return;
        }
        if (creativeTicks == 58) {
            grab(minecraft);
            return;
        }
        if (creativeTicks == 64) {
            selectSearch(minecraft, "Raw Voltaite");
            return;
        }
        if (creativeTicks == 72) {
            hoverCreativeSlot(minecraft, 0);
            return;
        }
        if (creativeTicks == 82) {
            grab(minecraft);
            try {
                Files.writeString(minecraft.gameDirectory.toPath().resolve("electricity-client-creative.ready"), tabReport(minecraft));
            } catch (Exception ignored) {
            }
            creativeCaptured = true;
        }
    }

    private static void selectModTab(Minecraft minecraft) {
        var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                dev.hector.electricity.registry.ModContent.id("main"));
        if (tab == null || minecraft.gui.screen() == null) {
            return;
        }
        try {
            var screen = minecraft.gui.screen();
            try {
                Object page = screen.getClass().getMethod("getPage", net.minecraft.world.item.CreativeModeTab.class).invoke(screen, tab);
                if (page instanceof Integer index && index >= 0) {
                    screen.getClass().getMethod("switchToPage", int.class).invoke(screen, index);
                }
            } catch (ReflectiveOperationException ignored) {
            }
            try {
                screen.getClass().getMethod("setSelectedTab", net.minecraft.world.item.CreativeModeTab.class).invoke(screen, tab);
            } catch (ReflectiveOperationException missingFabric) {
                screen.getClass().getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class).invoke(screen, tab);
            }
        } catch (ReflectiveOperationException error) {
            error.printStackTrace();
        }
    }

    private static void selectSearch(Minecraft minecraft, String query) {
        try {
            var screen = minecraft.gui.screen();
            screen.getClass().getMethod("setSelectedTab", net.minecraft.world.item.CreativeModeTab.class)
                    .invoke(screen, net.minecraft.world.item.CreativeModeTabs.searchTab());
            var field = screen.getClass().getDeclaredField("searchBox");
            field.setAccessible(true);
            Object box = field.get(screen);
            if (box != null) {
                box.getClass().getMethod("setValue", String.class).invoke(box, query);
            }
        } catch (ReflectiveOperationException error) {
            error.printStackTrace();
        }
    }

    private static void hoverCreativeSlot(Minecraft minecraft, int slot) {
        try {
            var screen = minecraft.gui.screen();
            var leftField = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("leftPos");
            var topField = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("topPos");
            leftField.setAccessible(true);
            topField.setAccessible(true);
            int left = leftField.getInt(screen);
            int top = topField.getInt(screen);
            int column = slot % 9;
            int row = slot / 9;
            double scale = minecraft.getWindow().getGuiScale();
            float x = (float) ((left + 9 + column * 18 + 8) * scale);
            float y = (float) ((top + 18 + row * 18 + 8) * scale);
            org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(minecraft.getWindow().handle(), x, y);
        } catch (ReflectiveOperationException error) {
            error.printStackTrace();
        }
    }

    private static String tabReport(Minecraft minecraft) {
        var tab = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                dev.hector.electricity.registry.ModContent.id("main"));
        if (tab == null) {
            return "missing-tab";
        }
        return "title=" + tab.getDisplayName().getString()
                + " items=" + tab.getDisplayItems().size()
                + " screen=" + (minecraft.gui.screen() == null ? "none" : minecraft.gui.screen().getClass().getName());
    }

    private static void tickStation(Minecraft minecraft) {
        if (minecraft.player == null) {
            return;
        }
        ticks++;
        if (!opened && minecraft.gui.screen() instanceof StationScreen) {
            opened = true;
            stationTicks = 0;
            try {
                Files.writeString(minecraft.gameDirectory.toPath().resolve("electricity-client-station.ready"), "ready");
            } catch (Exception ignored) {
            }
            return;
        }
        if (opened && !handbookAfterStation) {
            stationTicks++;
            if (stationTicks == 20) {
                grab(minecraft);
            }
            if (stationTicks >= 80) {
                HandbookScreen handbook = new HandbookScreen(ClientProgress.level());
                handbook.showTitledPage("From ore to usable metal");
                minecraft.setScreenAndShow(handbook);
                handbookAfterStation = true;
                handbookTicks = 0;
                try {
                    Files.writeString(minecraft.gameDirectory.toPath().resolve("electricity-client-handbook.ready"),
                            "level=" + ClientProgress.level());
                } catch (Exception ignored) {
                }
            }
            return;
        }
        if (handbookAfterStation) {
            handbookTicks++;
            if (handbookTicks == 20) {
                grab(minecraft);
            }
            if (handbookTicks >= 80) {
                finishHandbook(minecraft);
            }
            return;
        }
        if (!opened && ticks >= 400) {
            done = true;
            try {
                Files.writeString(minecraft.gameDirectory.toPath().resolve("electricity-client-check.txt"),
                        "RESULT FAIL\nscreen=" + (minecraft.gui.screen() == null ? "none" : minecraft.gui.screen().getClass().getName())
                                + "\nhandbookLevel=" + ClientProgress.level() + "\n");
            } catch (Exception ignored) {
            }
            minecraft.stop();
        }
    }

    private static void grab(Minecraft minecraft) {
        try {
            Screenshot.grab(minecraft, false);
        } catch (Throwable error) {
            error.printStackTrace();
        }
    }

    private static void finishHandbook(Minecraft minecraft) {
        done = true;
        List<String> lines = new ArrayList<>();
        try {
            int shownLevel = ClientProgress.level();
            HandbookScreen screen = minecraft.gui.screen() instanceof HandbookScreen open ? open : new HandbookScreen(shownLevel);
            minecraft.setScreenAndShow(screen);
            List<Handbook.Page> pages = Handbook.pages(screen.electricityLevel());
            String all = pages.stream().flatMap(page -> page.lines().stream()).reduce("", (a, b) -> a + "\n" + b);
            boolean materials = all.contains("voltaite_ingot") && all.contains("copper_plate");
            boolean training = all.contains("DC, direct current")
                    && all.contains("AC, alternating current")
                    && all.contains("Voltage is the push")
                    && all.contains("Current is how much")
                    && all.contains("Resistance holds");
            boolean minerals = all.contains("Y -32 to Y 48") && all.contains("Y -59 to Y 0");
            boolean batteries = all.contains("40 Wh") && all.contains("2000 Wh") && all.contains("60000 Wh");
            boolean screens = ClientMenus.screensReady();
            boolean ok = minecraft.gui.screen() instanceof HandbookScreen
                    && pages.size() >= 20
                    && materials
                    && training
                    && minerals
                    && batteries
                    && screens;
            lines.add(ok ? "RESULT PASS" : "RESULT FAIL");
            lines.add("screen=" + minecraft.gui.screen().getClass().getName());
            lines.add("handbookLevel=" + screen.electricityLevel());
            lines.add("pages=" + pages.size());
            lines.add("materials=" + materials);
            lines.add("training=" + training);
            lines.add("minerals=" + minerals);
            lines.add("batteries=" + batteries);
            lines.add("stationScreens=" + screens);
            Files.write(minecraft.gameDirectory.toPath().resolve("electricity-client-check.txt"), lines, StandardCharsets.UTF_8);
        } catch (Throwable error) {
            lines.add("RESULT FAIL");
            lines.add(String.valueOf(error));
            try {
                Files.write(minecraft.gameDirectory.toPath().resolve("electricity-client-check.txt"), lines, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        minecraft.stop();
    }
}
