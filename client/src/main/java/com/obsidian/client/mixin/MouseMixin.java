package com.obsidian.client.mixin;

import com.obsidian.client.ObsidianClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void obsidian$publishMouseInput(long window, int button, int action, int modifiers, CallbackInfo callbackInfo) {
        ObsidianClient.publishMouseInput(button, action, System.nanoTime());
    }
}
