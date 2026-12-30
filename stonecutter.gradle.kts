plugins {
    id("dev.kikugie.stonecutter")
    id("net.fabricmc.fabric-loom") version "1.19.7" apply false
    id("net.fabricmc.fabric-loom-remap") version "1.19.7" apply false
}

stonecutter active "26.3-fabric"

// The source is written for 26.3; these turn names back for older versions
stonecutter parameters {
    replacements.string(current.parsed < "1.21.11") {
        replace("net.minecraft.resources.Identifier", "net.minecraft.resources.ResourceLocation")
        replace("Identifier.fromNamespaceAndPath", "ResourceLocation.fromNamespaceAndPath")
        replace("net.minecraft.util.Util", "net.minecraft.Util")
    }
    replacements.string(current.parsed < "26.1") {
        replace("keymapping.v1.KeyMappingHelper", "keybinding.v1.KeyBindingHelper")
        replace("KeyMappingHelper.registerKeyMapping", "KeyBindingHelper.registerKeyBinding")
    }
    replacements.string(current.parsed < "26.3") {
        replace("InputConstants.Type.KEYBOARD", "InputConstants.Type.KEYSYM")
    }
}
