package io.github.obabasamich.bindstack.mixin;

import io.github.obabasamich.bindstack.gui.BindStackScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// The one place every screen goes through, so the Key Binds button of any mod's menu works too
//? if >=26.2 {
@Mixin(net.minecraft.client.gui.Gui.class)
//?} else
/*@Mixin(net.minecraft.client.Minecraft.class)*/
public abstract class SetScreenMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen bindstack$replaceKeyBinds(Screen screen) {
        return BindStackScreen.replace(screen);
    }
}
