package dev.hector.electricity.client;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.multiblock.Multiblocks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class MachineScreen extends Screen {
    private final BlockPos pos;

    public MachineScreen(BlockPos pos) {
        super(Component.literal("Machine"));
        this.pos = pos;
    }

    public BlockPos pos() {
        return pos;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int widthPanel = 248;
        int heightPanel = 148;
        int left = 8;
        int top = 16;
        graphics.fill(left, top, left + widthPanel, top + heightPanel, 0xF01B1F27);
        graphics.fill(left, top, left + widthPanel, top + 2, 0xFFC4843A);
        graphics.fill(left, top + heightPanel - 2, left + widthPanel, top + heightPanel, 0xFF3A4654);
        graphics.fill(left + 2, top + 2, left + 4, top + heightPanel - 2, 0xFF8A5A32);

        String name = "Machine";
        String status = "Idle";
        int fuel = 0;
        boolean lit = false;
        String formed = "";
        if (minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof ElectricalBlockEntity entity) {
            name = Multiblocks.pretty(entity.machineId());
            status = entity.status();
            fuel = entity.fuelTicks();
            var state = minecraft.level.getBlockState(pos);
            lit = state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
            if (Multiblocks.isController(entity.machineId())) {
                formed = Multiblocks.inspect(minecraft.level, pos, entity.machineId());
            }
        }
        graphics.text(font, name, left + 12, top + 10, 0xFFE8F7FA);
        graphics.text(font, lit ? "RUNNING" : "IDLE", left + 12, top + 22, lit ? 0xFF5EE0EA : 0xFFB0B8C0);

        graphics.text(font, "Fuel", left + 12, top + 32, 0xFFD7DEE6);
        graphics.fill(left + 12, top + 44, left + 236, top + 56, 0xFF10141A);
        int fuelWidth = Math.min(220, fuel / 8);
        graphics.fill(left + 14, top + 46, left + 14 + fuelWidth, top + 54, 0xFFE0A03A);
        graphics.text(font, fuel + " ticks", left + 12, top + 60, 0xFFFFD089);

        graphics.text(font, "Output", left + 12, top + 76, 0xFFD7DEE6);
        graphics.fill(left + 12, top + 88, left + 236, top + 100, 0xFF10141A);
        int outputWidth = lit ? 220 : 8;
        graphics.fill(left + 14, top + 90, left + 14 + outputWidth, top + 98, 0xFF3ED0DC);

        int y = top + 106;
        for (var line : font.split(Component.literal(status), 224)) {
            graphics.text(font, line, left + 12, y, 0xFFE6EEF2);
            y += 9;
            if (y > top + 124) {
                break;
            }
        }
        if (!formed.isEmpty() && y <= top + 132) {
            graphics.text(font, formed, left + 12, top + 132, formed.contains("assembled") ? 0xFF8BE0C8 : 0xFFFFB070);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
