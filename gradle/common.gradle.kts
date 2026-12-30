// Shared by build.gradle.kts and build.remap.gradle.kts
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

val minecraft = name.substringBeforeLast('-')
val deps = Properties().apply { rootProject.file("gradle/mc/$minecraft.properties").reader().use(::load) }

tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }

tasks.named<ProcessResources>("processResources") {
    val properties = mapOf(
        "version" to project.version.toString(),
        "minecraft" to deps.getProperty("fabric_minecraft"),
        "loader" to deps.getProperty("fabric_loader"),
        "java" to deps.getProperty("java"),
    )
    inputs.properties(properties)
    filesMatching(listOf("fabric.mod.json", "*.mixins.json")) { expand(properties) }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) { rename { "LICENSE_bindstack" } }
}

tasks.named<Test>("test") { useJUnitPlatform() }

// Puts the finished jar in a Prism instance after every build. local.properties (not in git) says where:
//   install.26.3=/path/to/instance/minecraft/mods
val local = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.reader()?.use(::load)
}
local.getProperty("install.$minecraft")?.let { target ->
    val jarTask = if (minecraft.startsWith("1.")) "remapJar" else "jar"
    val built = tasks.named(jarTask).map { it.outputs.files.singleFile }
    val install = tasks.register("installMod") {
        // Never install a jar whose tests fail
        dependsOn(jarTask, "test")
        outputs.upToDateWhen { false }
        doLast {
            val mods = file(target).toPath()
            require(Files.isDirectory(mods)) { "install folder not found: $mods" }
            val jar = built.get().toPath()
            // Write next to the old jar, then swap: a running game keeps reading its old file
            val temp = mods.resolve("${jar.fileName}.tmp")
            Files.copy(jar, temp, StandardCopyOption.REPLACE_EXISTING)
            Files.list(mods).use { files ->
                files.filter { it.fileName.toString().matches(Regex("bindstack-.*\\.jar")) && it.fileName != jar.fileName }
                    .toList().forEach(Files::delete)
            }
            Files.move(temp, mods.resolve(jar.fileName), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            println("Installed ${jar.fileName} in $mods")
        }
    }
    tasks.named("build") { dependsOn(install) }
}
