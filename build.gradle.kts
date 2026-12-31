plugins {
    java
}

group = "com.tyrianplugins"
version = "1.1.0"
description = "Drill, Haste and XP Boost enchantments for pickaxes"

java {
    toolchain {
        // Build with JDK 25, but emit Java 21 bytecode (see compileJava `release`) so 1.21.11 servers can run it.
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")

    testImplementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf("version" to project.version.toString(), "description" to (project.description ?: ""))
        inputs.properties(props)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }

    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    jar {
        archiveBaseName.set("TyraEnchants")
    }

    test {
        useJUnitPlatform()
    }
}
