import java.util.Properties

// Minecraft before 26.1 was obfuscated: Loom remaps it to Mojang's names
plugins {
    id("net.fabricmc.fabric-loom-remap")
}

val minecraft = name.substringBeforeLast('-')
val deps = Properties().apply { rootProject.file("gradle/mc/$minecraft.properties").reader().use(::load) }
fun dep(key: String): String = deps.getProperty(key) ?: error("gradle/mc/$minecraft.properties has no $key")
val javaVersion = dep("java").toInt()
val extraMods = (project.findProperty("extraMods") as String?)?.let { fileTree(it) { include("*.jar") }.files } ?: emptySet()

version = "${rootProject.property("mod_version")}+$minecraft"
group = rootProject.property("maven_group").toString()
base.archivesName = "bindstack"

repositories {
    maven("https://maven.terraformersmc.com/releases/")
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
}

loom {
    runs.configureEach { runDir("../../run/$minecraft") }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:${dep("fabric_loader")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${dep("fabric_api")}")
    // Unless the extra mods bring their own: these separate modules would win over a newer Fabric API
    if (extraMods.none { it.name.startsWith("fabric-api-") }) {
        productionRuntimeMods("net.fabricmc.fabric-api:fabric-api:${dep("fabric_api")}")
    }
    modCompileOnly("com.terraformersmc:modmenu:${dep("modmenu")}")
    modCompileOnly("maven.modrinth:malilib:${dep("malilib")}")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

apply(from = rootProject.file("gradle/common.gradle.kts"))

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach { options.release = javaVersion }

// The self-test on the built jar, in a production-like launch (scripts/selftest.sh runs it headless)
tasks.register<net.fabricmc.loom.task.prod.ClientProductionRunTask>("runSelfTest") {
    mods.from(tasks.named("remapJar"))
    mods.from(extraMods)
    jvmArgs.add("-Dbindstack.selftest=true")
    runDir = rootProject.layout.projectDirectory.dir("run/${project.findProperty("runName") ?: minecraft}")
    useXVFB = false
}
