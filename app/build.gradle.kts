plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Les secrets de signature viennent de l'environnement (CI). Sans eux, on signe en debug :
// l'APK s'installe quand même, mais la signature change d'un environnement à l'autre.
val releaseKeystore: String? = System.getenv("KEYSTORE_PATH")

android {
    namespace = "com.lh.brume"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.lh.brume"
        // Android 10 = API 29 (LineageOS 17.x)
        minSdk = 29
        targetSdk = 34
        versionCode = System.getenv("BRUME_VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("BRUME_VERSION_NAME") ?: "0.10-beta"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            if (releaseKeystore != null) {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (releaseKeystore != null) {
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.webkit:webkit:1.11.0")
    // Composants Material 3 (thème, cartes, boutons) et grille RecyclerView pour la vue des onglets
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.0")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
