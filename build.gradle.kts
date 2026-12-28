plugins {
    java
    id("com.diffplug.spotless") version "8.12.0"
    id("com.gradleup.shadow") version "9.6.1"
}

group = "net.sopamc"
version = "1.0.0"

val velocity = "com.velocitypowered:velocity-api:3.5.1"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.aikar.co/content/groups/aikar/")
}

dependencies {
    compileOnly(velocity)
    annotationProcessor(velocity)
    implementation("co.aikar:acf-velocity:0.5.1-SNAPSHOT")
    implementation("com.electronwill.night-config:toml:3.8.1")

    testImplementation(velocity)
    testImplementation(platform("org.junit:junit-bom:5.12.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core:3.27.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

spotless {
    java {
        palantirJavaFormat("2.103.0")
        removeUnusedImports()
        endWithNewline()
    }
}

val generatedSources = layout.buildDirectory.dir("generated/version")

val writeVersion = tasks.register("writeVersion") {
    val version = project.version.toString()
    val output = generatedSources
    inputs.property("version", version)
    outputs.dir(output)
    doLast {
        val file = output.get().file("net/sopamc/motd/BuildVersion.java").asFile
        file.parentFile.mkdirs()
        file.writeText(
            "package net.sopamc.motd;\n\nfinal class BuildVersion {\n\n" +
                "    static final String VERSION = \"$version\";\n\n    private BuildVersion() {}\n}\n"
        )
    }
}

sourceSets.main {
    java.srcDir(writeVersion)
}

tasks {
    compileJava {
        options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-classfile", "-Werror"))
    }

    jar {
        enabled = false
    }

    shadowJar {
        archiveClassifier = ""
        relocate("co.aikar.commands", "net.sopamc.motd.libs.commands")
        relocate("co.aikar.locales", "net.sopamc.motd.libs.locales")
        relocate("com.electronwill.nightconfig", "net.sopamc.motd.libs.nightconfig")
    }

    assemble {
        dependsOn(shadowJar)
    }

    test {
        useJUnitPlatform()
    }
}
