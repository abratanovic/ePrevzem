import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation

plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        // ./gradlew :tsp:runJvm
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        binaries {
            executable {
                mainClass.set("si.mentis.eprevzemmobile.tsp.MainKt")
            }
            // ./gradlew :tsp:runJvmTuning --args="bays29 eil101"
            executable(KotlinCompilation.MAIN_COMPILATION_NAME, "tuning") {
                mainClass.set("si.mentis.eprevzemmobile.tsp.ParameterTuningKt")
            }
            executable(KotlinCompilation.MAIN_COMPILATION_NAME, "benchmark") {
                mainClass.set("si.mentis.eprevzemmobile.tsp.BenchmarkKt")
            }
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// ./gradlew :tsp:runJvmBenchmark writes to results/ in the repository root, the root of the submission zip.
tasks.named<JavaExec>("runJvmBenchmark") {
    workingDir = rootDir.parentFile
}
