package io.github.obabasamich.bindstack.mixin;

import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.gui.BindStackScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.MouseHandler;
//? if >=1.21.9
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MouseHandler.class, priority = 100)
public abstract class MouseHandlerMixin {
    //? if >=1.21.9 {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void bindstack$onButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        int button = info.button(), modifiers = info.modifiers();
    //?} else {
    /*@Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void bindstack$onButton(long window, int button, int action, int modifiers, CallbackInfo ci) {
    *///?}
        Binds.setModifiers(Keys.modifiers(modifiers));
        if (BindStackScreen.capture(InputConstants.Type.MOUSE.getOrCreate(button), action != InputConstants.RELEASE)) {
            ci.cancel();
        }
    }
}
