plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.caffelatte23.pacenote.data"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 35
    }
    lint {
        warningsAsErrors = true
    }
}

dependencies {
    api(project(":core"))
    implementation(libs.room.runtime)
    implementation(libs.coroutines.android)
}
