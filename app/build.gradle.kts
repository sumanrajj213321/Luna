import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.firebase.crashlytics)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.vibeplay.vqrmkx"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
    val musicApiBaseUrl = providers.gradleProperty("MUSIC_API_BASE_URL").orElse("https://vibeplay-music.sumanrajj213321.workers.dev").get()
    buildConfigField("String", "MUSIC_API_BASE_URL", "\"${musicApiBaseUrl}\"")
    // GIPHY client key is supplied at build time; never store it in source control.
    val giphyApiKey = providers.gradleProperty("GIPHY_API_KEY").orElse(providers.environmentVariable("GIPHY_API_KEY")).orElse("").get()
    buildConfigField("String", "GIPHY_API_KEY", "\"${giphyApiKey}\"")
    val yunaApiBaseUrl = providers.gradleProperty("YUNA_API_BASE_URL").orElse("https://yuna-api.sumanrajj213321.workers.dev").get()
    buildConfigField("String", "YUNA_API_BASE_URL", "\"${yunaApiBaseUrl}\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    buildConfigField("String", "LIVEKIT_URL", "\"\"")
    buildConfigField("String", "LIVEKIT_TOKEN_ENDPOINT", "\"\"")
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  // Ship phone-focused APKs only. x86 variants are for emulators and unnecessarily
  // bundle large native voice SDK libraries into downloads for real Android phones.
  splits {
    abi {
      isEnable = true
      reset()
      include("arm64-v8a", "armeabi-v7a")
      isUniversalApk = false
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Apply R8 and resource shrinking to the downloadable debug APKs as well.
      // This keeps the existing debug signing identity while reducing app size.
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Generate static catalogue posters from the most complete visible frame of
// each exact gift animation. Pick the frame with the greatest non-transparent
// pixel coverage, rather than frame 0, so the thumbnail shows the fully revealed gift.
val giftPosterGeneratedResDir = layout.buildDirectory.dir("generated/res/giftAnimationPosters")
val generateGiftAnimationPosters by tasks.registering {
  val kissGif = layout.projectDirectory.file("src/main/res/drawable-nodpi/file_0000000009ac82089a3a470baa548d83.gif")
  val royalGardenGif = layout.projectDirectory.file("../gift-assets/royal_garden.gif")
  val coupleRingGif = layout.projectDirectory.file("src/main/res/drawable-nodpi/new_cp_ring.gif")
  val kissPng = giftPosterGeneratedResDir.map { it.file("drawable-nodpi/kiss_you_thumbnail.png") }
  val gardenPng = giftPosterGeneratedResDir.map { it.file("drawable-nodpi/royal_garden_thumbnail.png") }
  val coupleRingPng = giftPosterGeneratedResDir.map { it.file("drawable-nodpi/new_cp_ring_thumbnail.png") }
  inputs.files(kissGif, royalGardenGif, coupleRingGif)
  outputs.files(kissPng, gardenPng, coupleRingPng)
  doLast {
    fun writeMostCompleteFrame(source: File, destination: File) {
      require(source.isFile) { "Missing gift animation: ${source.absolutePath}" }
      val imageInput = javax.imageio.ImageIO.createImageInputStream(source)
        ?: error("Unable to open gift animation: ${source.name}")
      try {
        val reader = javax.imageio.ImageIO.getImageReaders(imageInput).asSequence().firstOrNull()
          ?: error("No GIF reader available for ${source.name}")
        try {
          reader.input = imageInput
          val count = reader.getNumImages(true)
          require(count > 0) { "Gift animation has no frames: ${source.name}" }
          var bestFrame: java.awt.image.BufferedImage? = null
          var bestCoverage = -1L
          for (index in 0 until count) {
            val frame = reader.read(index)
            var visiblePixels = 0L
            for (y in 0 until frame.height) {
              for (x in 0 until frame.width) {
                if ((frame.getRGB(x, y) ushr 24) != 0) visiblePixels++
              }
            }
            if (visiblePixels > bestCoverage) {
              bestCoverage = visiblePixels
              bestFrame = frame
            }
          }
          val target = destination
          target.parentFile.mkdirs()
          javax.imageio.ImageIO.write(bestFrame ?: error("No complete frame found in ${source.name}"), "png", target)
        } finally {
          reader.dispose()
        }
      } finally {
        imageInput.close()
      }
    }
    writeMostCompleteFrame(kissGif.asFile, kissPng.get().asFile)
    writeMostCompleteFrame(royalGardenGif.asFile, gardenPng.get().asFile)
    writeMostCompleteFrame(coupleRingGif.asFile, coupleRingPng.get().asFile)
  }
}
android.sourceSets.getByName("main").res.srcDir(layout.buildDirectory.dir("generated/res/giftAnimationPosters").get().asFile)
tasks.named("preBuild").configure { dependsOn(generateGiftAnimationPosters) }

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation("io.coil-kt:coil-gif:2.7.0")
  implementation("com.facebook.android:facebook-login:18.1.3")
  implementation("io.agora.rtc:voice-sdk:4.6.4")
  implementation("androidx.media3:media3-exoplayer:1.5.1")
  implementation("androidx.media3:media3-ui:1.5.1")
  implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation("com.google.firebase:firebase-functions")
  implementation(libs.firebase.auth)
  implementation(libs.firebase.crashlytics)
  implementation(libs.firebase.analytics)
  implementation("com.google.firebase:firebase-storage")
  implementation("com.google.firebase:firebase-messaging")
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

// Rebuild after refreshing the Super Admin animated frame asset.
