plugins {
    id("com.anatero.library")
    id("com.anatero.library-publish")
}

kotlin {
    // The iOS listener lives in iosMain, which only exists with the default hierarchy.
    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(anatero.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(project(":connectivity-testing"))
            implementation(anatero.kotlinx.coroutines.test)
        }
    }
}
