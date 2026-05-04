import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val f = rootProject.layout.projectDirectory.file("local.properties").asFile
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.pose.camera"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pose.camera"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BASE_URL", "\"https://api.posecamera.com/\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("boolean", "USE_LOCAL_POSE_ASSETS", "false")
        }
        debug {
            // 默认真机 USB + adb reverse tcp:3001。模拟器直连电脑主机：在 android/local.properties 写 pose.debug.baseUrl=http://10.0.2.2:3001/
            val fromFile = localProperties.getProperty("pose.debug.baseUrl")?.trim()?.takeIf { it.isNotEmpty() }
            val base = (fromFile ?: "http://127.0.0.1:3001/").let { if (it.endsWith("/")) it else "$it/" }
            buildConfigField("String", "BASE_URL", "\"$base\"")
            // 默认走后端 API；无后端调试内置图时：local.properties 写 pose.debug.localPoses=true
            val localPoses = localProperties.getProperty("pose.debug.localPoses")?.trim()?.lowercase()
            val useLocal = when (localPoses) {
                "true", "1", "yes" -> true
                else -> false
            }
            buildConfigField("boolean", "USE_LOCAL_POSE_ASSETS", "$useLocal")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // CameraX
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.camerax.video)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Network
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)

    // Coil
    implementation(libs.coil.compose)

    // DataStore
    implementation(libs.datastore.preferences)

    // Coroutines
    implementation(libs.coroutines.android)
}
