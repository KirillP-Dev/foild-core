import org.jetbrains.kotlin.gradle.dsl.JsModuleKind
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { id("org.jetbrains.kotlin.multiplatform") version "2.2.20" }

group = "dev.foilcards"
version = "1.4"

kotlin {
    jvm { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    // Only the extension, the embed and the preview ask for this.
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
