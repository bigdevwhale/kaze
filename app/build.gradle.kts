plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val releaseKeystore = System.getenv("SIGNING_KEYSTORE_PATH")?.let(::file)?.takeIf { it.exists() }

android {
    namespace = "app.kaze"
    compileSdk = 36
    if (project.hasProperty("audit")) sourceSets.getByName("debug") {
        java.srcDir("src/audit/java")
        manifest.srcFile("src/audit/AndroidManifest.xml")
    }
    System.getenv("KAZE_DEBUG_KEY")?.let { key ->
        signingConfigs.getByName("debug").storeFile = file(key)
    }
    defaultConfig {
        applicationId = "app.kaze.wind"
        if (project.hasProperty("audit")) applicationIdSuffix = ".audit"
        manifestPlaceholders["appLabel"] = if (project.hasProperty("audit")) "Kaze QA" else "Kaze"
        minSdk = 28
        targetSdk = 36
        versionCode = (System.getenv("VERSION_CODE") ?: "14").toInt()
        versionName = System.getenv("VERSION_NAME") ?: "0.5.2"
    }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(platform("androidx.compose:compose-bom:2025.10.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    if (!project.hasProperty("render")) exclude("**/RenderTest*")
    System.getenv("ROBO_DIR")?.let { systemProperty("robolectric.dependency.dir",it) }
}
