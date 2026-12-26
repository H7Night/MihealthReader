import java.time.LocalDate
import java.time.ZoneId

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Gradle rechecks this input when reusing the configuration cache across midnight.
abstract class ShanghaiBuildDate : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String = LocalDate.now(ZoneId.of("Asia/Shanghai")).toString()
}

val buildDate = providers.of(ShanghaiBuildDate::class) {}.get()

android {
    signingConfigs.getByName("debug").apply {
        storeFile = rootProject.file("dev-signing/shared-dev.p12")
        storeType = "PKCS12"
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
    }

    namespace = "com.jhon.mihealthreader"
    compileSdk = 36

    bundle { language { enableSplit = false } }
    defaultConfig {
        applicationId = "com.jhon.mihealthreader"
        minSdk = 26
        targetSdk = 36
        versionName = "v" + buildDate.replace('-', '.')
        versionCode = buildDate.replace("-", "").toInt()
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    buildFeatures {
        compose = true
        aidl = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Windows workaround: the AIDL tool embeds its full command line (with absolute paths) as a
// comment in the generated Java. When any path contains "\u" (e.g. "C:\Users\..."), javac's
// unicode-escape pre-processing fails with "illegal unicode escape". Strip that header line
// from the generated AIDL Java right before it is compiled.
tasks.configureEach {
    if (name.endsWith("JavaWithJavac")) {
        doFirst {
            fileTree(layout.buildDirectory.dir("generated/aidl_source_output_dir")) {
                include("**/*.java")
            }.forEach { f ->
                val text = f.readText()
                if (text.contains("Using:")) {
                    f.writeText(
                        text.lineSequence()
                            .filterNot { it.contains("Using:") }
                            .joinToString("\n"),
                    )
                }
            }
        }
    }
}

dependencies {
    implementation("com.materialkolor:material-kolor:4.0.5")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.libsu.core)
    implementation(libs.libsu.io)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.health.connect.client)
    implementation(libs.androidx.work.runtime)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)

    debugImplementation(libs.androidx.ui.tooling)
}
