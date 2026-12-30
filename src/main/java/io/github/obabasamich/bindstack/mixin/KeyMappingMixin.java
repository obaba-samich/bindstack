package io.github.obabasamich.bindstack.mixin;

import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.game.Owners;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    //? if >=1.21.11 {
    @Inject(method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILnet/minecraft/client/KeyMapping$Category;I)V", at = @At("RETURN"))
    //?} elif >=1.21.9 {
    /*@Inject(method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILnet/minecraft/client/KeyMapping$Category;)V", at = @At("RETURN"))
    *///?} else {
    /*@Inject(method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V", at = @At("RETURN"))
    *///?}
    private void bindstack$created(CallbackInfo ci) {
        Owners.record((KeyMapping) (Object) this);
        Binds.changed();
    }

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void bindstack$changed(CallbackInfo ci) {
        Binds.changed();
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void bindstack$set(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (Binds.setKey(key, down)) {
            ci.cancel();
        }
    }

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void bindstack$click(InputConstants.Key key, CallbackInfo ci) {
        if (Binds.click(key)) {
            ci.cancel();
        }
    }

    @Inject(method = "releaseAll", at = @At("HEAD"))
    private static void bindstack$releaseAll(CallbackInfo ci) {
        Binds.releasedAll();
    }

    @Inject(method = "setAll", at = @At("TAIL"))
    private static void bindstack$setAll(CallbackInfo ci) {
        Binds.takeUpHeldKeys();
    }

    //? if >=1.21.9 {
    @Inject(method = "matches(Lnet/minecraft/client/input/KeyEvent;)Z", at = @At("HEAD"), cancellable = true)
    private void bindstack$matches(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        bindstack$matches(InputConstants.getKey(event), cir);
    }

    @Inject(method = "matchesMouse", at = @At("HEAD"), cancellable = true)
    private void bindstack$matchesMouse(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        bindstack$matches(InputConstants.Type.MOUSE.getOrCreate(event.button()), cir);
    }
    //?} else {
    /*@Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void bindstack$matches(int key, int scancode, CallbackInfoReturnable<Boolean> cir) {
        bindstack$matches(InputConstants.getKey(key, scancode), cir);
    }

    @Inject(method = "matchesMouse", at = @At("HEAD"), cancellable = true)
    private void bindstack$matchesMouse(int button, CallbackInfoReturnable<Boolean> cir) {
        bindstack$matches(InputConstants.Type.MOUSE.getOrCreate(button), cir);
    }
    *///?}

    //? if >=26.2 {
    @Inject(method = "matches(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z", at = @At("HEAD"), cancellable = true)
    private void bindstack$matchesKey(InputConstants.Key key, CallbackInfoReturnable<Boolean> cir) {
        bindstack$matches(key, cir);
    }
    //?}

    @org.spongepowered.asm.mixin.Unique
    private void bindstack$matches(InputConstants.Key key, CallbackInfoReturnable<Boolean> cir) {
        Boolean matches = Binds.matches((KeyMapping) (Object) this, key);
        if (matches != null) {
            cir.setReturnValue(matches);
        }
    }

    // Hints such as "Press Ctrl + G to dismount"
    @Inject(method = "getTranslatedKeyMessage", at = @At("HEAD"), cancellable = true)
    private void bindstack$message(CallbackInfoReturnable<Component> cir) {
        List<Bind> binds = Binds.of((KeyMapping) (Object) this);
        if (!binds.isEmpty() && !binds.getFirst().held().isEmpty()) {
            cir.setReturnValue(Component.literal(Keys.label(binds.getFirst())));
        }
    }
}
