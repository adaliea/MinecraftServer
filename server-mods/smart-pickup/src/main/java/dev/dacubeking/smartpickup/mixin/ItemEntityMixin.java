package dev.dacubeking.smartpickup.mixin;

import dev.dacubeking.smartpickup.SmartPickup;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Shadow private int pickupDelay;
    @Shadow private @Nullable UUID target;

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void smartpickup$skipJunk(Player player, CallbackInfo ci) {
        // Leave it to vanilla while the item can't be picked up yet anyway, and for items
        // aimed at one player (/give overflow, items a dolphin or fox hands over).
        if (pickupDelay != 0 || target != null) return;
        if (player instanceof ServerPlayer sp && SmartPickup.shouldSkip(sp, ((ItemEntity) (Object) this).getItem())) {
            ci.cancel();
        }
    }
}
