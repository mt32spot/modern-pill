plugins { id("com.android.application") }

android {
    namespace = "dev.matt.modernpill"
    compileSdk = 34
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "dev.matt.modernpill"
        minSdk = 26
        targetSdk = 34
        versionCode = 13
        versionName = "2.1-modern"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Xposed API is provided by the framework at runtime (Vector/LSPosed) -> compileOnly
    compileOnly(project(":xposedstub"))
}
