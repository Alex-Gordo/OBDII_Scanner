plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.ui)
    implementation(compose.foundation)
}

tasks.register<JavaExec>("renderDesignShots") {
    group = "design"
    description = "Render the four design directions to PNG files."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.is300h.obd.design.RenderDesignShotsKt")
    val outDir = layout.buildDirectory.dir("design-shots")
    outputs.dir(outDir)
    args(outDir.get().asFile.absolutePath)
}
