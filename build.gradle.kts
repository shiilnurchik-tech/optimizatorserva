plugins {
    `java`
}

group = "ru.optimizator"
version = "2.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://oss.sonatype.org/content/groups/public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.20.4-R0.1-SNAPSHOT")
    compileOnly("org.jetbrains:annotations:24.1.0")
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(17)
    }

    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf(
            "version" to version,
            "project" to mapOf("version" to version)
        )
        inputs.properties(props)
        filesMatching(listOf("plugin.yml", "paper-plugin.yml")) {
            expand(props)
        }
    }

    jar {
        archiveBaseName.set("OptimizatorServer")
        archiveClassifier.set("")
        manifest {
            attributes(
                "Built-By" to "OptimizatorServer",
                "Specification-Title" to "OptimizatorServer",
                "Specification-Version" to project.version
            )
        }
    }
}
