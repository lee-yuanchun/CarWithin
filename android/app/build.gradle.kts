plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.carwithin"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.xmz28.carwithin"
        minSdk = 26
        targetSdk = 36
        // CI 可用 -PcarwithinVersionCode / -PcarwithinVersionName 覆盖，本地构建沿用发布号。
        // 合并上游 1.2.1 后接续本分支已发布的 1.2.2（版本号 10202），保证安装包可覆盖升级。
        versionCode = (providers.gradleProperty("carwithinVersionCode").orNull?.toIntOrNull()) ?: 10205
        versionName = providers.gradleProperty("carwithinVersionName").orNull ?: "1.2.5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 配置了签名密钥的环境（GitHub Secrets）使用正式签名，否则用调试签名，保证产物可直接安装。
    val releaseKeystore = System.getenv("CARWITHIN_KEYSTORE")
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("CARWITHIN_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CARWITHIN_KEY_ALIAS")
                keyPassword = System.getenv("CARWITHIN_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
    }
    packaging {
        // DL telemetry uses Bouncy Castle secp256k1 ECDH, not the Picnic signature implementation.
        resources.excludes += "org/bouncycastle/pqc/crypto/picnic/*.bin.properties"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("org.bouncycastle:bcprov-jdk18on:1.79")
    implementation("com.google.zxing:core:3.5.3")
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303") // Use real JSON parsing in JVM protocol tests.
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
