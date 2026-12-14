plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

version = "1.5.1"

sourceSets.main {
    java.srcDir(rootProject.file("common/src/main/java"))
}
base.archivesName = "Onlysleep-Fabric"

val minecraftVersion = "26.4"
val fabricApiVersion = "0.169.4+26.4"

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion}")
    implementation("net.fabricmc:fabric-loader:0.20.1")
    implementation("net.fabricmc.fabric-api:fabric-api:${fabricApiVersion}")

    implementation("me.lucko:fabric-permissions-api:0.7.2")
    include("me.lucko:fabric-permissions-api:0.7.2")

    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.13.4")
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks {
    processResources {
        filesMatching("fabric.mod.json") {
            expand("version" to version)
        }
    }

    compileJava {
        options.encoding = "UTF-8"
        options.release = 25
    }

    compileTestJava {
        options.encoding = "UTF-8"
        options.release = 25
    }

    test {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
        }
    }
}
