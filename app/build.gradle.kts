import java.util.Properties

plugins {
    id("com.android.application")
}

// Each automatic build on GitHub gets a higher number, so a new APK installs over the old one.
val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

// The signing key and its passwords are kept out of the repository.
// On GitHub they come from the repository's secrets; on your own computer
// from app/almanac.keystore and keystore.properties (both ignored by git).
val localSigning = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingSecret(env: String, prop: String): String? =
    System.getenv(env) ?: localSigning.getProperty(prop)

android {
    namespace = "com.witchsalmanac.widget"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.witchsalmanac.almanac"
        minSdk = 26
        targetSdk = 34
        versionCode = buildNumber
        versionName = "1.$buildNumber"
    }

    // One fixed key for every build, so updates install over each other without losing your spells.
    // It is only for installing on your own phone, not for the Play Store.
    signingConfigs {
        create("almanac") {
            storeFile = file("almanac.keystore")
            storePassword = signingSecret("ALMANAC_STORE_PASSWORD", "storePassword")
            keyAlias = "almanac"
            keyPassword = signingSecret("ALMANAC_KEY_PASSWORD", "keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("almanac")
        }
        debug {
            signingConfig = signingConfigs.getByName("almanac")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

// No libraries needed: the app uses only the Android framework.
