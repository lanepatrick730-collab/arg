package com.argmod.client.mixin;

import com.argmod.client.LeaveLock;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public class PauseScreenMixin {
    // Runs when "Save and Quit" / "Disconnect" is clicked. Cancelling it keeps you in the world.
    @Inject(method = "onDisconnect", at = @At("HEAD"), cancellable = true)
    private void argmod$lockLeave(CallbackInfo ci) {
        if (LeaveLock.isLocked()) {
            ci.cancel();
            LeaveLock.onLeaveAttempt();
        }
    }
}
