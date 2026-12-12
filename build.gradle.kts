import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    id("com.nexustools.knode.jest")
}

kotlin {
    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":common"))
            api("com.nexustools.knode:web:0.1.0-SNAPSHOT")
        }
        jsMain.dependencies {
            implementation(libs.wrappers.browser)
        }
        val commonJest = maybeCreate("commonJest").apply {
            dependencies {
                implementation("com.nexustools.knode.jest:core:0.1.0-SNAPSHOT")
                implementation("com.nexustools.knode.extensions.socket.io:client:0.1.0-SNAPSHOT")
            }
        }
    }
}
