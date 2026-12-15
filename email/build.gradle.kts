plugins {
    java
}

group = "top.mrxiaom"
version = "1.0.0"

@Suppress("VulnerableLibrariesLocal")
dependencies {
    compileOnly("org.spigotmc:spigot-api:1.12.2-R0.1-SNAPSHOT")

    // Permission API
    compileOnly("net.milkbowl.vault:VaultAPI:1.7") { isTransitive = false }
    compileOnly("net.luckperms:api:5.4")

    // Dependency Plugins
    compileOnly(rootProject)
    compileOnly("com.github.MrXiaoM:Emailer:v2.1.8") { isTransitive = false }

    implementation("org.jetbrains:annotations:24.0.0")
}

tasks {
    processResources {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        from("LICENSE")
        from(sourceSets.main.get().resources.srcDirs) {
            expand("version" to version)
            include("plugin.yml")
        }
    }
}
