import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kover)
    alias(libs.plugins.ksp)
    id("jacoco")
    alias(libs.plugins.detekt)
    alias(libs.plugins.kotlin.serialization)
}

detekt {
    toolVersion = libs.versions.detekt.get()
    config.setFrom(file("${project.rootDir}/config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    allRules = false
    autoCorrect = true
}

kover {
    reports {
        filters {
            excludes {
                classes(
                    "*.BuildConfig",
                    "*.R",
                    "*.R$*",
                    "*Preview*",
                    "*.di.*",
                    "*.core.navigation.*",
                    "*.features.diet.presentation.MealPlanDayRowKt",
                    "*.features.exercise.presentation.ExercisePlanDayRowKt",
                    "*.features.settings.presentation.SettingsRowKt",
                    "*.features.diet.presentation.edit.EditMealSheetKt",
                    "*.features.diet.presentation.edit.EditMealSheetCallbacks",
                    "*.features.exercise.presentation.edit.EditExerciseSheetKt",
                    "*.features.exercise.presentation.edit.EditExerciseSheetCallbacks",
                    "*.ui.components.BottomSheetKt",
                    "*.ui.components.InputTextSectionsKt",
                    "*.features.photo.presentation.components.CompareHeroKt",
                    "*.features.photo.presentation.components.EmptyPhotoPlaceholderKt",
                    "*.features.photo.presentation.components.PhotoTileKt",
                    "*.features.photo.presentation.components.PhotoTypeTabsKt",
                    "*.features.photo.presentation.components.TimelineRailKt",
                )
            }
        }
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

val releaseSigningProperties = rootProject.loadReleaseSigningProperties()
val hasCompleteReleaseSigning = releaseSigningProperties?.hasRequiredReleaseSigningKeys() == true
val isReleaseSigningRequired = providers.gradleProperty("requireReleaseSigning").map(String::toBoolean).getOrElse(false)

if (isReleaseSigningRequired && !hasCompleteReleaseSigning) {
    val missingKeys = releaseSigningProperties.missingReleaseSigningKeys().joinToString()
    val verifyReleaseSigning = tasks.register("verifyReleaseSigning") {
        doLast {
            throw GradleException(
                "Release signing is required (-PrequireReleaseSigning=true) but keystore.properties " +
                    "at the repo root is missing, unreadable or incomplete. Missing keys: $missingKeys.",
            )
        }
    }
    tasks.named { it == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseSigning) }
}

android {
    namespace = "com.emm.mybest"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.emm.mybest"
        minSdk = 30
        targetSdk = 36
        versionCode = providers.gradleProperty("versionCode").map(String::toInt).getOrElse(1)
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    sourceSets {
        getByName("androidTest") {
            assets.directories.add("$projectDir/schemas")
        }
    }

    signingConfigs {
        if (hasCompleteReleaseSigning) {
            create("config") {
                keyAlias = releaseSigningProperties?.getProperty("keyAlias")
                keyPassword = releaseSigningProperties?.getProperty("keyPassword")
                storeFile = file(releaseSigningProperties?.getProperty("storeFile").orEmpty())
                storePassword = releaseSigningProperties?.getProperty("storePassword")
            }
        }
    }

    buildTypes {
        create("qa") {
            initWith(getByName("release"))
            // Fast validation build for day-to-day development.
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.findByName("config") ?: signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("config") ?: signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        localeFilters += listOf("es")
    }
    lint {
        disable += "Instantiatable"
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
        )
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.withType<Test>().configureEach {
    inputs.dir("src/main/kotlin")
        .withPropertyName("sourcesReadByProjectStructureTest")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    extensions.configure(JacocoTaskExtension::class.java) {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

val jacocoClassDirs = files(
    fileTree("${layout.buildDirectory.get().asFile}/intermediates/javac/debug/compileDebugJavaWithJavac/classes") {
        exclude(appJacocoExcludes)
    },
    fileTree("${layout.buildDirectory.get().asFile}/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes") {
        exclude(appJacocoExcludes)
    },
)
val jacocoSourceDirs = files("src/main/java", "src/main/kotlin")
val jacocoExecData = fileTree(layout.buildDirectory) {
    include("jacoco/testDebugUnitTest.exec")
    include("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    classDirectories.setFrom(jacocoClassDirs)
    sourceDirectories.setFrom(jacocoSourceDirs)
    executionData.setFrom(jacocoExecData)
}

dependencies {
    detektPlugins(libs.detekt.formatting)
    detektPlugins(libs.detekt.compose.rules)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.material.icons.extended)
    
    // Koin
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    
    // Coil
    implementation(libs.coil.compose)
    
    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.exifinterface)
    ksp(libs.androidx.room.compiler)

    // DataStore
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.collections.immutable)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // Stats (Vico)
    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)
    
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.work.testing)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

}
