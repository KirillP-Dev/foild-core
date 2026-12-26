import org.jetbrains.kotlin.gradle.dsl.JsModuleKind
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { id("org.jetbrains.kotlin.multiplatform") version "2.2.20" }

group = "dev.foilcards"
version = "1.2"

kotlin {
    jvm { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    // One plain script for foild-extension and foild-embed. Their build.sh asks for it with -Pweb, so the app builds without it.
    if (project.hasProperty("web")) js {
        outputModuleName.set("foild")
        browser()
        binaries.executable()
        compilerOptions {
            moduleKind.set(JsModuleKind.MODULE_PLAIN)
            sourceMap.set(false)
        }
    }
}
