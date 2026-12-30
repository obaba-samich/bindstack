package io.github.obabasamich.bindstack.mixin;

import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.gui.BindStackScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
//? if >=1.21.9
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Early, so a key pressed to set a bind doesn't trigger another mod's hotkey
@Mixin(value = KeyboardHandler.class, priority = 100)
public abstract class KeyboardHandlerMixin {
    //? if >=1.21.9 {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void bindstack$keyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
        Binds.setModifiers(Keys.modifiers(event.modifiers()));
        InputConstants.Key key = InputConstants.getKey(event);
    //?} else {
    /*@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void bindstack$keyPress(long window, int keyCode, int scancode, int action, int modifiers, CallbackInfo ci) {
        Binds.setModifiers(Keys.modifiers(modifiers));
        InputConstants.Key key = InputConstants.getKey(keyCode, scancode);
    *///?}
        if (BindStackScreen.capture(key, action != InputConstants.RELEASE)) {
            ci.cancel();
        }
    }
}
