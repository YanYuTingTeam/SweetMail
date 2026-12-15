import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import top.mrxiaom.gradle.LibraryHelper
import java.util.Locale

plugins {
    java
    `maven-publish`
    id("com.gradleup.shadow") version "9.3.0"
    id("com.github.gmazzo.buildconfig") version "5.6.7"
}
buildscript {
    repositories.mavenCentral()
    dependencies.classpath("top.mrxiaom:LibrariesResolver-Gradle:1.8.3")
}

var isRelease = gradle.startParameter.taskNames.run {
    contains("release") || contains("publishToMavenLocal")
}
val targetJavaVersion = 8
java {
    disableAutoTargetJvm()
    val javaVersion = JavaVersion.toVersion(targetJavaVersion)
    if (JavaVersion.current() < javaVersion) {
        toolchain.languageVersion.set(JavaLanguageVersion.of(targetJavaVersion))
    }
    withSourcesJar()
    withJavadocJar()
}

println("Group:   $group")
println("Version: $version")

allprojects {
    apply(plugin="java")
    repositories {
        if (Locale.getDefault().country == "CN") {
            maven("https://mirrors.huaweicloud.com/repository/maven/")
        }
        mavenCentral()
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
        maven("https://mvn.lumine.io/repository/maven/")
        maven("https://repo.codemc.io/repository/maven-public/")
        maven("https://repo.helpch.at/releases/")
        maven("https://jitpack.io")
        maven("https://repo.rosewooddev.io/repository/public/")
        maven("https://libraries.minecraft.net/")
        maven("https://r.irepo.space/maven/")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        if (targetJavaVersion >= 10 || JavaVersion.current().isJava10Compatible) {
            options.release.set(targetJavaVersion)
        }
    }
}

val base = LibraryHelper(project)
val adventureModules = listOf("api", "text-minimessage", "text-serializer-gson", "text-serializer-json-legacy-impl", "text-serializer-legacy")
    .map { "net.kyori:adventure-$it:4.25.0" }
val privateAdventure = configurations.create("privateAdventure") {
    isCanBeConsumed = false
    exclude(group = "org.jetbrains", module = "annotations")
    exclude(group = "com.google.auto.service", module = "auto-service-annotations")
}
val packagePrivateAdventure = tasks.register<ShadowJar>("packagePrivateAdventure") {
    configurations.set(listOf(privateAdventure))
    archiveClassifier.set("adventure-runtime")
    // Keep the server's Gson signatures in Bukkit-facing code and bundled hooks.
    relocate("com.google.gson", "top.mrxiaom.sweetmail.libs.gson")
    mergeServiceFiles()
}

@Suppress("VulnerableLibrariesLocal")
dependencies {
    // Minecraft
    compileOnly("org.spigotmc:spigot-api:1.12.2-R0.1-SNAPSHOT")
    compileOnly("com.mojang:authlib:1.5.25")

    // API
    compileOnly("net.milkbowl.vault:VaultAPI:1.7") { isTransitive = false }

    // Dependency Plugins
    compileOnly("me.clip:placeholderapi:2.11.6") { isTransitive = false }
    compileOnly("com.github.MascusJeoraly:LanguageUtils:1.9") { isTransitive = false }
    compileOnly("com.github.dmulloy2:ProtocolLib:4.8.0") { isTransitive = false }
    compileOnly("pers.neige.neigeitems:NeigeItems:1.21.145") { isTransitive = false }

    compileOnly("io.lumine:Mythic-Dist:4.13.0") { isTransitive = false }

    compileOnly(base.depend.annotations)
    compileOnly("org.jspecify:jspecify:1.0.0")

    base.library("org.slf4j:slf4j-api:2.0.16")
    base.library(base.depend.HikariCP)
    adventureModules.forEach { add(privateAdventure.name, it) }
    add(privateAdventure.name, "com.google.code.gson:gson:2.10.1")
    compileOnly("com.google.code.gson:gson:2.8.0")
    implementation(files(packagePrivateAdventure.flatMap { it.archiveFile }))

    // Shadow Dependency
    implementation("de.tr7zw:item-nbt-api:2.16.2")
    implementation(base.depend.EvalEx)
    implementation(base.resolver.lite)
}

buildConfig {
    className("BuildConstants")
    packageName("top.mrxiaom.sweetmail")

    base.doResolveLibraries()
    buildConfigField("String", "VERSION", "\"${project.version}\"")
    buildConfigField("java.time.Instant", "BUILD_TIME", "java.time.Instant.ofEpochSecond(${System.currentTimeMillis() / 1000L}L)")

    buildConfigField("String[]", "RESOLVED_LIBRARIES", base.join())
}

tasks {
    shadowJar {
        configurations.add(project.configurations.runtimeClasspath.get())
        relocate("net.kyori", "top.mrxiaom.sweetmail.libs.kyori")
        mergeServiceFiles()
        mapOf(
            "de.tr7zw.changeme.nbtapi" to "nbtapi",
            "com.ezylang.evalex" to "evalex",
            "top.mrxiaom.pluginbase.resolver" to "resolver",
        ).forEach { (original, target) ->
            relocate(original, "top.mrxiaom.sweetmail.utils.$target")
        }
    }
    this.register("release")
    val jarName = "${project.name}-$version-plugin.jar"
    val copyTask = register<Copy>("copyBuildArtifact") {
        dependsOn(shadowJar)
        from(shadowJar.get().outputs)
        rename { jarName }
        into(rootProject.file("out"))
    }
    build {
        dependsOn(copyTask)
    }
    processResources {
        inputs.property("releaseBuild", isRelease)
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        from("LICENSE")
        from(sourceSets.main.get().resources.srcDirs) {
            expand(
                "version" to if (isRelease) version else "$version-unstable",
            )
            include("plugin.yml")
        }
    }
    javadoc {
        (options as? StandardJavadocDocletOptions)?.apply {
            links("https://hub.spigotmc.org/javadocs/spigot/")

            locale("zh_CN")
            charset("UTF-8")
            encoding("UTF-8")
            docEncoding("UTF-8")
            addBooleanOption("keywords", true)
            addBooleanOption("Xdoclint:none", true)

            val currentJavaVersion = JavaVersion.current()
            if (currentJavaVersion > JavaVersion.VERSION_1_9) {
                addBooleanOption("html5", true)
            }
        }
    }
}
publishing {
    publications {
        create<MavenPublication>("mavenRelease") {
            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            artifact(tasks["shadowJar"]).classifier = null
            artifact(tasks["sourcesJar"])
            artifact(tasks["javadocJar"])
        }
    }
}
