package io.github.obabasamich.bindstack.mixin;

import fi.dy.masa.malilib.hotkeys.KeybindMulti;
import io.github.obabasamich.bindstack.compat.MalilibCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mods that ask whether a hotkey is held also get an answer for its extra binds. */
@Mixin(value = KeybindMulti.class, remap = false)
public abstract class KeybindMultiMixin {
    @Inject(method = "isKeybindHeld", at = @At("RETURN"), cancellable = true)
    private void bindstack$isKeybindHeld(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && MalilibCompat.extraBinds(this).stream().anyMatch(KeybindMulti::isKeybindHeld)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isPressed", at = @At("RETURN"), cancellable = true)
    private void bindstack$isPressed(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && MalilibCompat.extraBinds(this).stream().anyMatch(KeybindMulti::isPressed)) {
            cir.setReturnValue(true);
        }
    }
}
