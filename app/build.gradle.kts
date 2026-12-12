import java.util.zip.GZIPInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val compressedAvatar = layout.projectDirectory.file("src/main/avatar/praisejarvis_armor.glb.gz")
val generatedAvatarAssets = layout.buildDirectory.dir("generated/praisejarvis/assets")
val preparePraiseJarvisAvatar by tasks.registering {
    inputs.file(compressedAvatar)
    val generatedModel = generatedAvatarAssets.map { it.file("models/praisejarvis_armor.glb") }
    outputs.file(generatedModel)
    doLast {
        val target = generatedModel.get().asFile
        target.parentFile.mkdirs()
        GZIPInputStream(compressedAvatar.asFile.inputStream()).use { input ->
            target.outputStream().buffered().use { output -> input.copyTo(output) }
        }
    }
}

android {
    namespace = "com.praisejarvis.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.praisejarvis.app"
        minSdk = 29
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 16
        versionName = "1.5.0"
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true }
    sourceSets.getByName("main").assets.srcDir(generatedAvatarAssets)
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21) } }

tasks.named("preBuild").configure { dependsOn(preparePraiseJarvisAvatar) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-android:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:image-labeling:17.0.9")
    implementation("com.google.mlkit:genai-prompt:1.0.0-beta5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0")
    implementation("io.github.sceneview:sceneview:4.34.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
