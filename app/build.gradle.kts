import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.mlptech.faverin"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.mlptech.faverin"
        minSdk = 27
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                val caminhoKeystore = keystoreProperties.getProperty("storeFile")
                    ?: error("Propriedade 'storeFile' não encontrada no keystore.properties")
                val arquivoKeystore = file(caminhoKeystore)
                require(arquivoKeystore.exists()) {
                    "Arquivo de keystore não encontrado em: ${arquivoKeystore.absolutePath}"
                }

                storeFile = arquivoKeystore
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Firebase (Auth + Firestore)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    // Login moderno com Conta Google (Credential Manager)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.google.id)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Gera automaticamente o APK renomeado (FaverIn-v1.0.apk) ao compilar o release
tasks.matching { it.name == "assembleRelease" }.configureEach {
    val versao = android.defaultConfig.versionName ?: "1.0"
    val pastaSaida = layout.buildDirectory.dir("outputs/apk/release")

    doLast {
        val dir = pastaSaida.get().asFile
        val apkOriginal = File(dir, "app-release.apk")
        val apkRenomeado = File(dir, "FaverIn-v$versao.apk")

        if (apkOriginal.exists()) {
            apkOriginal.copyTo(apkRenomeado, overwrite = true)
            println("APK renomeado gerado em: ${apkRenomeado.absolutePath}")
        }
    }
}