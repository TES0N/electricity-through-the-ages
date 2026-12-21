package dev.hector.electricity.mixin;

import dev.hector.electricity.craft.Metalworking;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public class ResultSlotMixin {
    @Inject(method = "onTake", at = @At("HEAD"))
    private void electricity$captureMetalworkingTool(Player player, ItemStack stack, CallbackInfo ci) {
        Metalworking.captureTool(player);
    }

    @Inject(method = "onTake", at = @At("TAIL"))
    private void electricity$wearMetalworkingTools(Player player, ItemStack stack, CallbackInfo ci) {
        Metalworking.wearAfterCraft(player, stack);
    }
}
