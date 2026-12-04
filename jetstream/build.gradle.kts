/*
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(17)
}

// radio.m3u is the single source of truth for the stations. It is copied into
// the APK assets at build time so the app always ships the playlist in the
// repository root.
val radioAssetsDir = layout.buildDirectory.dir("generated/radioAssets")
val copyRadioPlaylist = tasks.register<Copy>("copyRadioPlaylist") {
    from(rootProject.layout.projectDirectory.file("radio.m3u"))
    into(radioAssetsDir)
}

android {
    namespace = "com.google.jetstream"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.google.jetstream"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    sourceSets["main"].assets.srcDir(radioAssetsDir)

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

tasks.named("preBuild") {
    dependsOn(copyRadioPlaylist)
}

tasks.withType<Test>().configureEach {
    systemProperty("radio.playlist.path", rootProject.file("radio.m3u").absolutePath)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui.tooling.preview)

    // Material components optimized for TV apps
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.material.icons.extended)

    // ViewModel in Compose
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Artwork loading
    implementation(libs.coil.compose)

    // Streaming playback and background media session
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    // SplashScreen
    implementation(libs.androidx.core.splashscreen)

    // Compose Previews
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Playlist parser tests
    testImplementation(libs.junit4)
}
