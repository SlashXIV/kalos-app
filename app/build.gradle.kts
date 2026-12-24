import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    // Embarque le baseline profile généré par :baselineprofile dans le build de publication.
    alias(libs.plugins.baselineprofile)
}

// Release signing config, loaded from keystore.properties at the repo root (git-ignored,
// never committed). Absent that file (fresh clone, CI without secrets), the release build
// falls back to the debug signature so it still assembles — it just isn't Play-ready.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) load(FileInputStream(keystorePropertiesFile))
}
val hasReleaseKeystore = keystorePropertiesFile.exists()

// Une seule version à changer. Formule × 1000 gardée jusqu'à la 5.0.0 : celle de l'atelier (× 100)
// donnerait un code inférieur à 44000, refusé par Android comme un retour en arrière.
val appVersion = "4.5.0"
val appVersionCode = appVersion.split(".").map(String::toInt).let { (major, minor, patch) -> major * 10_000 + minor * 1_000 + patch }

ksp {
    // Room schema JSONs are committed under app/schemas/ so migrations can be
    // diffed in PRs and verified via MigrationTestHelper.
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.kalos.app"
    compileSdk = 35

    // Exported Room schemas feed MigrationTestHelper in instrumented tests.
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    defaultConfig {
        applicationId = "com.kalos.app"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        debug {
            // Un build d'essai ne remplace jamais la vraie app ni ses données.
            applicationIdSuffix = ".debug"
        }
        release {
            // R8 on since v4.1.0: keep rules in proguard-rules.pro cover kotlinx.serialization
            // (backup, workout draft, OpenFoodFacts) and enums stored by name.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Sign with the release key when keystore.properties is present; otherwise fall
            // back to debug signing so the build still assembles.
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Avertissements antérieurs à la refonte 4.0 figés ici : tout nouvel avertissement doit se voir.
    lint { baseline = file("lint-baseline.xml") }

    // Les ViewModels écrivent dans le journal Android, absent des tests JVM.
    testOptions { unitTests.isReturnDefaultValues = true }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

baselineProfile {
    // Jamais pendant assembleRelease : la génération installe et désinstalle l'app sur TOUS les appareils
    // branchés (téléphone compris, ses données avec). Elle se lance à part, émulateur seul :
    // ANDROID_SERIAL=emulator-5554 ./gradlew :app:generateBaselineProfile
    automaticGenerationDuringBuild = false
}

dependencies {
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))
    // Core
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.activity.compose)
    implementation(libs.splashscreen)
    implementation(libs.work.runtime.ktx)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)

    // Navigation
    implementation(libs.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Coroutines
    implementation(libs.coroutines.android)

    // CameraX + ML Kit : codes-barres. Le modèle est embarqué, la lecture se fait sur le téléphone ;
    // l'envoi de statistiques qu'il apporte est retiré dans le manifeste.
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.mlkit.barcode)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.junit.ext)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.room.testing)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}
