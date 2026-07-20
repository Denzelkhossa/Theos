plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val whiteLabelApplicationId = providers.gradleProperty("THEOS_APPLICATION_ID").orElse("com.theoslms.app")
val whiteLabelAppName = providers.gradleProperty("THEOS_APP_NAME").orElse("Theos LMS")
val whiteLabelPrimaryColor = providers.gradleProperty("THEOS_PRIMARY_COLOR").orElse("#14213D")
val whiteLabelSecondaryColor = providers.gradleProperty("THEOS_SECONDARY_COLOR").orElse("#D4A017")
val supabaseUrl = providers.gradleProperty("THEOS_SUPABASE_URL").orElse("")
val supabaseAnonKey = providers.gradleProperty("THEOS_SUPABASE_ANON_KEY").orElse("")
val whiteLabelVersionCode = providers.gradleProperty("THEOS_VERSION_CODE").orElse("3")
val whiteLabelVersionName = providers.gradleProperty("THEOS_VERSION_NAME").orElse("2.0.0-saas-foundation")

android {
    namespace = "com.theoslms.app"
    compileSdk = 36

    defaultConfig {
        applicationId = whiteLabelApplicationId.get()
        minSdk = 26
        targetSdk = 36
        versionCode = whiteLabelVersionCode.get().toInt()
        versionName = whiteLabelVersionName.get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
        buildConfigField("boolean", "DEMO_MODE", "false")
        buildConfigField("String", "API_BASE_URL", "\"https://api.example.invalid/api/v1/\"")
        buildConfigField("String", "BRAND_APP_NAME", "\"${whiteLabelAppName.get().replace("\"", "\\\"")}\"")
        buildConfigField("String", "BRAND_PRIMARY_HEX", "\"${whiteLabelPrimaryColor.get()}\"")
        buildConfigField("String", "BRAND_SECONDARY_HEX", "\"${whiteLabelSecondaryColor.get()}\"")
        buildConfigField("String", "SUPABASE_URL", "\"${supabaseUrl.get()}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${supabaseAnonKey.get()}\"")
        manifestPlaceholders["appLabel"] = whiteLabelAppName.get()
        val tenantSlug = providers.gradleProperty("THEOS_TENANT_SLUG").orElse("bereano").get()
        buildConfigField("String", "TENANT_SLUG", "\"$tenantSlug\"")
    }

    flavorDimensions += "dataSource"
    productFlavors {
        create("demo") {
            dimension = "dataSource"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            buildConfigField("boolean", "DEMO_MODE", "true")
        }
        create("cloud") {
            dimension = "dataSource"
            buildConfigField("boolean", "DEMO_MODE", "false")
        }
    }

    signingConfigs {
        create("release") {
            val keyStorePath = providers.gradleProperty("THEOS_KEYSTORE_PATH").orNull
            if (!keyStorePath.isNullOrBlank()) {
                storeFile = file(keyStorePath)
                storePassword = providers.gradleProperty("THEOS_KEYSTORE_PASSWORD").orNull
                keyAlias = providers.gradleProperty("THEOS_KEY_ALIAS").orNull
                keyPassword = providers.gradleProperty("THEOS_KEY_PASSWORD").orNull
            }
        }
    }

    buildTypes {
        debug {
            val debugApiUrl = providers.gradleProperty("THEOS_API_BASE_URL")
                .orElse("http://10.0.2.2:8080/api/v1/").get()
            buildConfigField("String", "API_BASE_URL", "\"$debugApiUrl\"")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        release {
            val configuredReleaseSigning = signingConfigs.getByName("release")
            if (configuredReleaseSigning.storeFile?.exists() == true) {
                signingConfig = configuredReleaseSigning
            }
            val releaseApiUrl = providers.gradleProperty("THEOS_API_BASE_URL")
                .orElse("https://api.example.invalid/api/v1/").get()
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiUrl\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kapt {
    correctErrorTypes = true
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
        arg("room.incremental", "true")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.navigation:navigation-compose:2.9.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.room:room-runtime:2.7.1")
    implementation("androidx.room:room-ktx:2.7.1")
    kapt("androidx.room:room-compiler:2.7.1")

    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("androidx.media3:media3-exoplayer:1.7.1")
    implementation("androidx.media3:media3-ui:1.7.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("io.ktor:ktor-client-core:3.5.1")
    implementation("io.ktor:ktor-client-okhttp:3.5.1")
    implementation("io.ktor:ktor-client-content-negotiation:3.5.1")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.5.1")
    implementation("io.ktor:ktor-client-logging:3.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
