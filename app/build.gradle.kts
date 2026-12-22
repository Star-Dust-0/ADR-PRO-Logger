plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.ELE.ADR.Merger"
    minSdk = 26
    targetSdk = 36
    versionCode = 12
    versionName = "2.3.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    vectorDrawables { useSupportLibrary = true }
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }
  buildFeatures {
    viewBinding = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    freeCompilerArgs.add("-Xskip-metadata-version-check")
  }
}

// Exclude official Jetpack / Material modules replaced by SESL equivalents in tribalfs/oneui-design.
configurations.all {
  exclude(group = "androidx.core", module = "core")
  exclude(group = "androidx.core", module = "core-ktx")
  exclude(group = "androidx.customview", module = "customview")
  exclude(group = "androidx.coordinatorlayout", module = "coordinatorlayout")
  exclude(group = "androidx.drawerlayout", module = "drawerlayout")
  exclude(group = "androidx.viewpager2", module = "viewpager2")
  exclude(group = "androidx.viewpager", module = "viewpager")
  exclude(group = "androidx.appcompat", module = "appcompat")
  exclude(group = "androidx.fragment", module = "fragment")
  exclude(group = "androidx.fragment", module = "fragment-ktx")
  exclude(group = "androidx.preference", module = "preference")
  exclude(group = "androidx.recyclerview", module = "recyclerview")
  exclude(group = "androidx.slidingpanelayout", module = "slidingpanelayout")
  exclude(group = "androidx.swiperefreshlayout", module = "swiperefreshlayout")
  exclude(group = "com.google.android.material", module = "material")
}

dependencies {
    implementation(libs.oneui.icons)
  implementation(libs.oneui.design)
  implementation(libs.androidx.activity.ktx)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.documentfile)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.ktx)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)

  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.junit.rule)

  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  androidTestImplementation(libs.androidx.uiautomator)

  "ksp"(libs.androidx.room.compiler)
}
