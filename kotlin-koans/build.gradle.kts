plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.jetbrains.annotations)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
