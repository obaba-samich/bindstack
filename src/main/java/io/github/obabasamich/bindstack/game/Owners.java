package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.BindStack;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.KeyMapping;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Finds out which mod a key mapping belongs to. Minecraft doesn't keep track of that. */
public final class Owners {
    public static final String MINECRAFT = "minecraft";
    // Classes that led to the key mapping's constructor, nearest first
    private static final Map<String, List<String>> CREATORS = new ConcurrentHashMap<>();
    private static final Map<String, String> OWNERS = new HashMap<>();
    private static final Map<String, String> CLASS_OWNERS = new HashMap<>();

    private Owners() {
    }

    /** Called from the constructor of every key mapping. */
    public static void record(KeyMapping mapping) {
        List<String> classes = StackWalker.getInstance().walk(frames -> frames.map(StackWalker.StackFrame::getClassName)
                .filter(name -> !name.startsWith("java.") && !name.startsWith("io.github.obabasamich.bindstack."))
                .distinct().limit(12).toList());
        CREATORS.put(mapping.getName(), classes);
    }

    public static String of(KeyMapping mapping) {
        return OWNERS.computeIfAbsent(mapping.getName(), name -> find(mapping));
    }

    public static String name(String mod) {
        if (mod.equals(MINECRAFT)) {
            return "Minecraft";
        }
        return FabricLoader.getInstance().getModContainer(mod).map(container -> container.getMetadata().getName()).orElse(mod);
    }

    private static String find(KeyMapping mapping) {
        List<String> creators = CREATORS.getOrDefault(mapping.getName(), List.of());
        // Minecraft's own ones are fields of Options
        boolean vanilla = creators.stream().filter(name -> !isKeyMapping(name)).findFirst().filter(Owners::isOptions).isPresent();
        if (vanilla) {
            return MINECRAFT;
        }
        //? if >=1.21.9 {
        String namespace = mapping.getCategory().id().getNamespace();
        if (!namespace.equals(MINECRAFT) && isMod(namespace)) {
            return namespace;
        }
        //?}
        for (String part : (mapping.getName() + "." + Categories.key(mapping)).toLowerCase(Locale.ROOT).split("[.:/]")) {
            if (part.length() > 2 && !part.equals(MINECRAFT) && isMod(part)) {
                return part;
            }
        }
        for (String creator : creators) {
            String mod = ofClass(creator);
            if (!mod.isEmpty()) {
                return mod;
            }
        }
        return MINECRAFT;
    }

    private static boolean isKeyMapping(String className) {
        return className.equals(KeyMapping.class.getName()) || className.equals(net.minecraft.client.ToggleKeyMapping.class.getName());
    }

    private static boolean isOptions(String className) {
        return className.equals(net.minecraft.client.Options.class.getName());
    }

    private static boolean isMod(String id) {
        return !id.equals("java") && !id.equals("fabricloader") && FabricLoader.getInstance().isModLoaded(id);
    }

    /** The mod that contains a class, or empty. */
    public static String ofClass(String name) {
        return CLASS_OWNERS.computeIfAbsent(name, Owners::findClass);
    }

    private static String findClass(String name) {
        if (name.startsWith("net.minecraft.") || name.startsWith("com.mojang.") || name.startsWith("net.fabricmc.") || name.startsWith("knot")) {
            return "";
        }
        String file = name.replace('.', '/') + ".class";
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String id = mod.getMetadata().getId();
            if (isMod(id) && !id.equals(MINECRAFT) && mod.findPath(file).isPresent()) {
                return id;
            }
        }
        BindStack.LOGGER.debug("No mod contains {}", name);
        return "";
    }

    /** The mod with this display name, or the name itself. MaLiLib only knows display names. */
    public static String byName(String modName) {
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (mod.getMetadata().getName().equalsIgnoreCase(modName) || mod.getMetadata().getId().equalsIgnoreCase(modName)) {
                return mod.getMetadata().getId();
            }
        }
        return modName.toLowerCase(Locale.ROOT);
    }
}
