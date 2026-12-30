package io.github.obabasamich.bindstack.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("ALL")
    static Map<String, KeyMapping> bindstack$all() {
        throw new AssertionError();
    }

    @Accessor("clickCount")
    int bindstack$getClickCount();

    @Accessor("clickCount")
    void bindstack$setClickCount(int count);
}
