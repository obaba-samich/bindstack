package io.github.obabasamich.bindstack.mixin;

import net.minecraft.client.KeyboardHandler;
//? if >=1.21.9
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the self-test press keys the way the window does. */
@Mixin(KeyboardHandler.class)
public interface InputInvokers {
    //? if >=1.21.9 {
    @Invoker("keyPress")
    void bindstack$keyPress(long window, int action, KeyEvent event);
    //?} else {
    /*@Invoker("keyPress")
    void bindstack$keyPress(long window, int keyCode, int scancode, int action, int modifiers);
    *///?}
}
