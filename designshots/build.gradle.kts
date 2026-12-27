plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvmToolchain(17)
    sourceSets.named("main") {
        kotlin.srcDir("../app/src/main/kotlin/dev/is300h/obd/lfa")
        resources.srcDir("../app/src/main/res/font")
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.ui)
    implementation(compose.foundation)
}

tasks.register<JavaExec>("renderDesignShots") {
    group = "design"
    description = "Render the four design directions to PNG files."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.is300h.obd.design.RenderRound2Kt")
    val outDir = layout.buildDirectory.dir("design-shots")
    outputs.dir(outDir)
    args(outDir.get().asFile.absolutePath)
}

tasks.register<JavaExec>("renderEngineDemo") {
    group = "design"
    description = "Render the procedural V10 demo WAV and matching cluster frames."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.is300h.obd.design.RenderEngineDemoKt")
    val outDir = layout.buildDirectory.dir("engine-demo")
    outputs.dir(outDir)
    args(outDir.get().asFile.absolutePath)
    if (project.hasProperty("audioOnly")) args("audio")
}

tasks.register<JavaExec>("needlePlateCheck") {
    group = "verification"
    description = "Fail if the tach needle paints over the centre readouts or breaks along its axis."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.is300h.obd.design.NeedlePlateCheckKt")
}

tasks.named("check") {
    dependsOn("needlePlateCheck")
}

tasks.register<JavaExec>("renderLfaCluster") {
    group = "design"
    description = "Render the LFA cluster prototype stills and frame sequence."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.is300h.obd.design.RenderLfaKt")
    val outDir = layout.buildDirectory.dir("lfa-shots")
    outputs.dir(outDir)
    args(outDir.get().asFile.absolutePath)
    maxHeapSize = "1g"
    providers.gradleProperty("only").orNull?.let { systemProperty("only", it) }
    if (project.hasProperty("stills")) args("stills")
    if (project.hasProperty("motion")) args("motion")
}
