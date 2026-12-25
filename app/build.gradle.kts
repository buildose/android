import java.io.FileInputStream
import java.util.Properties

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
  if (keystorePropertiesFile.exists()) {
    FileInputStream(keystorePropertiesFile).use { load(it) }
  }
}

fun releaseSigningValue(envName: String, propName: String): String? =
  providers.environmentVariable(envName).orNull ?: keystoreProperties.getProperty(propName)

val releaseStoreFile = releaseSigningValue("BUILDOSE_KEYSTORE_PATH", "storeFile")
val releaseStorePassword = releaseSigningValue("BUILDOSE_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = releaseSigningValue("BUILDOSE_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = releaseSigningValue("BUILDOSE_KEY_PASSWORD", "keyPassword")
val hasReleaseKeystore = listOf(
  releaseStoreFile,
  releaseStorePassword,
  releaseKeyAlias,
  releaseKeyPassword,
).all { !it.isNullOrBlank() }

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.apollo)
  alias(libs.plugins.spotless)
  alias(libs.plugins.detekt)
}

android {
  namespace = "com.buildose.android"
  compileSdk = 37
  defaultConfig {
    applicationId = "com.buildose.android"
    minSdk = 24
    targetSdk = 37
    versionCode = 7
    versionName = "1.4.0"
    buildConfigField("String", "GRAPHQL_ENDPOINT", "\"https://buildose.com/graphql\"")
    buildConfigField("String", "OAUTH_AUTHORIZE_URL", "\"https://buildose.com/oauth/authorize\"")
    buildConfigField("String", "OAUTH_TOKEN_URL", "\"https://buildose.com/oauth/token\"")
    buildConfigField("String", "OAUTH_REDIRECT_URI", "\"com.buildose.android://oauth2redirect\"")
    buildConfigField("String", "OAUTH_CLIENT_ID", "\"FFdg1uFgio0sWKy4t7YRriWawr0_-FLjUjY9To341fM\"")
    manifestPlaceholders["appAuthRedirectScheme"] = "com.buildose.android"
  }

  signingConfigs {
    if (hasReleaseKeystore) {
      create("release") {
        storeFile = file(releaseStoreFile!!)
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      signingConfig = signingConfigs.findByName("release")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
    debug {
      isMinifyEnabled = false
      isDebuggable = true
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }
  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
  lint {
    abortOnError = false
    warningsAsErrors = false
    checkReleaseBuilds = false
    enable += setOf(
      "Overdraw",
      "UnusedResources",
      "ObsoleteSdkInt",
      "AutoboxingStateCreation",
      "FrequentlyChangedStateReadInComposition",
    )
  }
}

apollo {
  service("service") {
    packageName.set("com.buildose.android.graphql")
    srcDir("src/main/graphql")
    schemaFiles.from("src/main/graphql/schema/buildose.graphqls")
    mapScalar("DateTime", "kotlin.String")
    mapScalar("Date", "kotlin.String")
    mapScalar("BigDecimal", "kotlin.String")
    mapScalar("JSON", "kotlin.String")
  }
}

kotlin {
  jvmToolchain(17)
}

composeCompiler {
  reportsDestination.set(layout.buildDirectory.dir("compose_compiler"))
  metricsDestination.set(layout.buildDirectory.dir("compose_compiler"))
}

spotless {
  kotlin {
    target("src/**/*.kt")
    targetExclude("**/build/**/*.kt")
    ktlint().editorConfigOverride(
      mapOf(
        "indent_size" to "2",
        "continuation_indent_size" to "2",
        "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
      ),
    )
    trimTrailingWhitespace()
    endWithNewline()
  }
  kotlinGradle {
    target("*.gradle.kts")
    ktlint().editorConfigOverride(mapOf("indent_size" to "2"))
    trimTrailingWhitespace()
    endWithNewline()
  }
}

detekt {
  buildUponDefaultConfig.set(true)
  config.setFrom(rootProject.file("config/detekt/detekt.yml"))
  source.setFrom("src/main/kotlin", "src/test/kotlin")
  parallel.set(true)
}

dependencies {
  detektPlugins(libs.compose.rules.detekt)
  debugImplementation(libs.leakcanary.android)
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.viewmodel.savedstate)

  // Compose Material 3
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.adaptive)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.foundation)
  implementation(libs.androidx.compose.animation)
  implementation(libs.androidx.compose.runtime)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Network - OkHttp
  implementation(libs.okhttp)
  implementation(libs.okhttp.logging)
  implementation(libs.okio)
  implementation(libs.timber)

  // GraphQL - Apollo Kotlin
  implementation(libs.apollo.runtime)
  implementation(libs.apollo.http.cache)

  // DataStore for secure token storage
  implementation(libs.datastore.preferences)
  implementation(libs.datastore.core)

  // Image loading - Coil
  implementation(libs.coil.compose)

  // Serialization
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.serialization.core)

  // Security & Auth - DataStore + Tink AEAD, AppAuth + Custom Tabs, Biometric, Credential Manager
  implementation(libs.tink.android)
  implementation(libs.appauth)
  implementation(libs.androidx.browser)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.credential.manager)

  // Navigation 3
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Testing
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

}