import java.util.Properties

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.dagger.hilt.android")
    id("kotlin-kapt")
}

android {
    namespace = "com.zimparkspos.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zimparkspos.mobile"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "BASE_URL", "\"${localProperties["BASE_URL"]}\"")
        buildConfigField("String", "DEVICE_SETTINGS_PIN", "\"${localProperties.getProperty("DEVICE_SETTINGS_PIN", "1234")}\"")
        buildConfigField("String", "DB_NAME", "\"${localProperties.getProperty("DB_NAME", "zimparks_fiscal.db")}\"")
        buildConfigField("String", "BLIND_CASHUP", "\"${localProperties.getProperty("BLIND_CASHUP", "true")}\"")
        buildConfigField("String", "CASHUP_HISTORY_ENABLED", "\"${localProperties.getProperty("CASHUP_HISTORY_ENABLED", "true")}\"")
        buildConfigField("String", "ORG_TIN",     "\"${localProperties.getProperty("org.tin",     "220094391")}\"")
        buildConfigField("String", "ORG_VAT_REG", "\"${localProperties.getProperty("org.vat_reg", "2000101822")}\"")
        buildConfigField("boolean", "FISCAL_CLOSE_DAY_ENABLED", localProperties.getProperty("FISCAL_CLOSE_DAY_ENABLED", "true"))
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.datastore)
    implementation(libs.material.icons.extended)
    implementation(libs.coil)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.zxing.core)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    kapt(libs.room.compiler)

    // OkHttp EventSource for SSE
    implementation("com.squareup.okhttp3:okhttp-sse:4.12.0")

    // Newland N910 Pro printer SDK
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))
}
