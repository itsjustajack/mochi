plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "com.itsjustajack.charactermaker"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.itsjustajack.charactermaker"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
    }

    // The key comes from CI secrets (written to app/release.keystore by the workflow).
    signingConfigs {
        create("shared") {
            storeFile = file(System.getenv("CM_KEYSTORE_PATH") ?: "release.keystore")
            storePassword = System.getenv("CM_KEY_PASSWORD") ?: "android"
            keyAlias = System.getenv("CM_KEY_ALIAS") ?: "scriptbuilder"
            keyPassword = System.getenv("CM_KEY_PASSWORD") ?: "android"
        }
    }
    buildTypes {
        release {
            // No shrinking: JGit uses reflection and optional desktop-only classes.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging {
        resources {
            excludes += listOf("META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.SF", "META-INF/*.RSA", "META-INF/*.DSA", "about.html", "plugin.properties", "META-INF/eclipse.inf")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    // Clones the public repos the person adds (no login, no token).
    implementation("org.eclipse.jgit:org.eclipse.jgit:5.13.3.202401111512-r")
    implementation("org.slf4j:slf4j-nop:1.7.36")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
