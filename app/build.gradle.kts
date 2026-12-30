plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.lopex57.inicio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lopex57.inicio"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "1.8.1"
    }

    // A chave de testes não fica no repositório. Com ela em app/debug.keystore, o
    // instalador gerado aqui atualiza por cima dos que estão na pasta instaladores.
    val chaveDeTestes = file("debug.keystore")
    if (chaveDeTestes.exists()) {
        signingConfigs {
            getByName("debug") {
                storeFile = chaveDeTestes
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

// Só para os testes. O instalador continua sem nenhuma biblioteca além da do Kotlin.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
