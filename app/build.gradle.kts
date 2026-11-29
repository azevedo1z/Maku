import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Optional release signing: only configured when keystore.properties (git-ignored) is in the root.
val keystoreProperties = rootProject.file("keystore.properties")
    .takeIf { it.exists() }
    ?.let { file -> Properties().apply { file.inputStream().use(::load) } }

android {
    namespace = "io.github.azevedo1z.maku"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.azevedo1z.maku"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "0.1.1"
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    testOptions {
        // Lets JVM tests build plain Android value objects (MediaFormat, BufferInfo) for fakes.
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += setOf("kotlin/**", "META-INF/*.kotlin_module", "META-INF/*.version")
        }
    }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.register("checkReleaseApkSize") {
    description = "Fails if the release APK exceeds the size budget."
    dependsOn("assembleRelease")
    val budgetBytes = 150_000L
    val apkDirectory = layout.buildDirectory.dir("outputs/apk/release")
    doLast {
        val apks = apkDirectory.get().asFile.listFiles { file -> file.extension == "apk" }.orEmpty()
        check(apks.isNotEmpty()) { "No release APK found" }
        apks.forEach { apk ->
            println("${apk.name}: ${apk.length()} bytes (budget: $budgetBytes)")
            check(apk.length() <= budgetBytes) { "${apk.name} exceeds the size budget" }
        }
    }
}
