plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt)
}
android {
    namespace = "cu.surpin.app"
    compileSdk = 37
    defaultConfig {
        applicationId = "cu.surpin.app"
        minSdk = 26
        targetSdk = 37
        versionCode = providers.environmentVariable("SURPIN_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("SURPIN_VERSION_NAME").orNull ?: "0.1.0"
    }
    signingConfigs {
        create("surpinRelease") {
            val path = providers.environmentVariable("SURPIN_KEYSTORE_PATH").orNull
            if (path != null) storeFile = file(path)
            storePassword = providers.environmentVariable("SURPIN_KEYSTORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("SURPIN_KEY_ALIAS").orNull
            keyPassword = providers.environmentVariable("SURPIN_KEYSTORE_PASSWORD").orNull
        }
    }
    buildTypes {
        getByName("release") { signingConfig = signingConfigs.getByName("surpinRelease") }
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
kapt { correctErrorTypes = true }
dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.core.splashscreen)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.barcode.scanning)
    implementation(libs.gson)
    implementation(libs.work.runtime)
    kapt(libs.hilt.compiler)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.datastore.preferences)
    kapt(libs.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.coroutines.test)
}
