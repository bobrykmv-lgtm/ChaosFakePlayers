plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

group = "gg.chaossmp"
version = "1.0.0"

base {
    archivesName.set("ChaosFakePlayers")
}

repositories {
    mavenCentral()
    maven {
        url = uri("https://maven.leafmc.one/snapshots/")
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    paperweight.devBundle(
        "cn.dreeam.leaf",
        "1.21.11-R0.1-SNAPSHOT"
    )
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.processResources {
    filteringCharset = "UTF-8"

    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}
