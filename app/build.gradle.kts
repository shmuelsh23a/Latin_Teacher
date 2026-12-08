plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The Android runtime that the screen tests run on. Gradle fetches it, so the tests need no network of their own.
val robolectricSdk: Configuration by configurations.creating
val robolectricSdkDir = layout.buildDirectory.dir("robolectric-sdk")
val copyRobolectricSdk by tasks.registering(Copy::class) {
    from(robolectricSdk)
    into(robolectricSdkDir)
}

// The extras this build has, by name (docs/PLAN.md, section 8: every extra is a module).
// -Pfeatures=none builds the app without any; -Pfeatures=a,b with those only.
val allFeatures = listOf("streakFreeze", "sounds")
val features = providers.gradleProperty("features").orNull
    ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() && it != "none" }
    ?.onEach { require(it in allFeatures) { "unknown feature $it: the features are $allFeatures" } }
    ?: allFeatures

android {
    namespace = "org.latinteacher.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.latinteacher.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 23
        versionName = "1.0-rc13"
        buildConfigField("boolean", "STREAK_FREEZE", ("streakFreeze" in features).toString())
        buildConfigField("boolean", "SOUNDS", ("sounds" in features).toString())
    }
    // The upload key is yours alone and is never in the repository. The build signs the release when it is
    // given one in the environment (docs/store/release.md); without it the release bundle is unsigned.
    val uploadKeystore: String? = System.getenv("UPLOAD_KEYSTORE_FILE")
    signingConfigs {
        if (!uploadKeystore.isNullOrEmpty()) {
            create("upload") {
                storeFile = file(uploadKeystore)
                storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            // R8 takes out the code and the resources the app never uses, and shortens the names of what is left.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Without the upload key the release is unsigned and cannot be installed. To try it on a device,
            // -PdebugSigned signs it with Android's debug key, which no store accepts.
            signingConfig = signingConfigs.findByName("upload")
                ?: signingConfigs.getByName("debug").takeIf { providers.gradleProperty("debugSigned").orNull.let { it != null && it != "false" } }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        noCompress += "db"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true          // the screen tests run the real app on the JVM
            all {
                it.dependsOn(copyRobolectricSdk)
                it.systemProperty("robolectric.offline", "true")
                it.systemProperty("robolectric.dependency.dir", robolectricSdkDir.get().asFile.path)
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("a11y.strict", providers.gradleProperty("a11yStrict").getOrElse("true"))
                it.maxHeapSize = "2g"
            }
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.3")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("org.robolectric:robolectric:4.15.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.46.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.46.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    robolectricSdk("org.robolectric:android-all-instrumented:15-robolectric-12650502-i7")
}
