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
val allFeatures = listOf("streakFreeze", "sounds", "readAloud", "companion")
val features = providers.gradleProperty("features").orNull
    ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() && it != "none" }
    ?.onEach { require(it in allFeatures) { "unknown feature $it: the features are $allFeatures" } }
    ?: allFeatures
// The sound of the course is part of every build that has the feature readAloud (docs/PLAN.md, decision 23).
// Until 1.0-rc16 a build carried it only when asked to with -PreadAloudPack: that switch is gone, and is
// refused, so that nobody takes -PreadAloudPack=false for a build without the sound.
require(providers.gradleProperty("readAloudPack").orNull == null) {
    "-PreadAloudPack is no more: every build with the feature readAloud carries the sound, and -Pfeatures without readAloud leaves it out"
}
val readAloudPack = "readAloud" in features

android {
    namespace = "org.latinteacher.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.latinteacher.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 33
        versionName = "1.0-rc23"
        buildConfigField("boolean", "STREAK_FREEZE", ("streakFreeze" in features).toString())
        buildConfigField("boolean", "SOUNDS", ("sounds" in features).toString())
        buildConfigField("boolean", "READ_ALOUD", ("readAloud" in features).toString())
        buildConfigField("boolean", "COMPANION", ("companion" in features).toString())
        // the widget of the companion is named in the manifest, which reads there whether this build has it
        resValue("bool", "companion_widget", ("companion" in features).toString())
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
        // a file of the read-aloud pack is played from where it lies in the APK, so it is stored as it is
        noCompress += listOf("db", "ogg")
    }
    // The sound of the course (roadmap R9) is in the app itself, in the base install, by the owner's decision
    // of 2026-12-13 (docs/PLAN.md, decision 23): the folder packs/readAloud becomes part of the app's assets
    // in every build that has the feature readAloud. A build without the feature carries no sound.
    if (readAloudPack) {
        // The pack holds a folder for each voice, with the list of its sounds. Which voices the app offers is
        // the app's to say (extras/ReadAloud.kt, Reader); what is held here is that each voice of the pack is whole
        val pack = file("packs/readAloud/readaloud")
        val inside = (pack.listFiles() ?: emptyArray()).sortedBy { it.name }
        // everything in the folder goes into the app, so nothing may lie there but the voices: not a file of a
        // voice the pack no longer has, not a voice half made, which has no list yet, and not the text of a
        // licence, since the pack is under the terms of the course (docs/PLAN.md, decision 20)
        val strays = inside.filter { !it.isDirectory || !it.resolve("index.json").isFile }
        require(strays.isEmpty()) {
            "in app/packs/readAloud/readaloud, and not a voice with its list: " +
                strays.take(5).joinToString { it.name } + (if (strays.size > 5) " and ${strays.size - 5} more" else "")
        }
        val voices = inside.filter { it.isDirectory }
        require(voices.isNotEmpty()) { "the pack is not in app/packs/readAloud: pipeline/speak.py makes it" }
        for (voice in voices) {
            // the list alone would build an app with a button on every sentence and no sound behind any. The
            // list is read as an input of the configuration, so that a changed list is looked at again
            val list = providers.fileContents(layout.projectDirectory.file("packs/readAloud/readaloud/${voice.name}/index.json")).asText.get()
            val named = ((groovy.json.JsonSlurper().parseText(list) as Map<*, *>)["names"] as? List<*>)?.takeIf { it.isNotEmpty() }
                ?: error("the list of ${voice.name} names no sounds: pipeline/speak.py makes it")
            val missing = named.count { !voice.resolve("$it.ogg").isFile }
            require(missing == 0) { "not in app/packs/readAloud/readaloud/${voice.name}: $missing of the sounds that its list names (pipeline/speak.py makes them)" }
            // and nothing lies beside them: a sound of a text the course no longer has would go into the app unseen
            val wanted = named.mapTo(HashSet()) { "$it.ogg" } + "index.json"
            val others = (voice.list() ?: emptyArray()).filter { it !in wanted }.sorted()
            require(others.isEmpty()) {
                "in app/packs/readAloud/readaloud/${voice.name}, and not a sound that its list names: " +
                    others.take(5).joinToString() + (if (others.size > 5) " and ${others.size - 5} more" else "")
            }
        }
        sourceSets["main"].assets.srcDir("packs/readAloud")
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
                it.systemProperty("readAloudPack", readAloudPack.toString())      // ReadAloudTest reads the pack the app carries
                // the walk through the app reads the lists of the pack from where they lie, in every build
                it.inputs.files(fileTree("packs/readAloud/readaloud") { include("*/index.json") })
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
