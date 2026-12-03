import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
    id("jacoco")
}

// Contraseñas del keystore (archivo keystore.properties en la raíz, NO se sube a GitHub)
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// IP del PC donde corren los microservicios (solo para el teléfono físico).
// Se define en local.properties:  ms.host=192.168.1.50
val msHost: String = Properties().let { props ->
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { props.load(it) }
    props.getProperty("ms.host", "192.168.1.100")
}

android {
    namespace = "cl.duoc.cloro"
    compileSdk = 34

    defaultConfig {
        applicationId = "cl.duoc.cloro"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "MS_HOST", "\"$msHost\"")
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore.jks")
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug { enableUnitTestCoverage = true }   // genera datos de cobertura al correr los tests
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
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
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Evita el aviso de MockK/ByteBuddy en JDK 21+ (el primer flag evita fallos en JDK 17)
        unitTests.all {
            it.jvmArgs("-XX:+IgnoreUnrecognizedVMOptions", "-XX:+EnableDynamicAgentLoading")
        }
    }

    testCoverage { jacocoVersion = "0.8.12" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")

    // Persistencia local
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Preferencias y sesión (Guía 12)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Consumo de API
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Tareas en segundo plano (revisión periódica + notificaciones)
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Pruebas unitarias
    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.13.12")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}

// ---- Reporte de cobertura (./gradlew jacocoReporte) ----
// Se mide solo la lógica: se excluye UI (Compose), tema, navegación, notificaciones,
// utilidades de Android y las clases que dependen de Context/DataStore/Room.
tasks.register<JacocoReport>("jacocoReporte") {
    group = "verification"
    description = "Ejecuta los tests unitarios y genera el reporte de cobertura de la lógica"
    dependsOn("testDebugUnitTest")

    val build = layout.buildDirectory.get().asFile
    val excluidos = listOf(
        "**/R.class", "**/R\$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/ui/screens/**", "**/ui/components/**", "**/ui/navigation/**", "**/ui/theme/**",
        "**/notif/**", "**/util/**", "**/data/local/**", "**/data/remote/Servidores*",
        "**/repository/PreferenciasRepository*",
        "**/MainActivity*", "**/ClorApp*", "**/*ComposableSingletons*", "**/*\$\$inlined*"
    )

    reports {
        html.required.set(true)
        xml.required.set(true)
    }
    classDirectories.setFrom(fileTree("$build/tmp/kotlin-classes/debug") { exclude(excluidos) })
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(build) { include("outputs/unit_test_code_coverage/debugUnitTest/*.exec") })
}