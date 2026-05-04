plugins {
    alias(libs.plugins.android.application)
     id("com.google.gms.google-services") // Commented out to fix missing google-services.json error
}

android {
    namespace = "com.softly.eventify"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.softly.eventify"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)

    // Add Mockito for unit testing models
    testImplementation("org.mockito:mockito-core:4.11.0")
    testImplementation("org.mockito:mockito-inline:4.11.0")

    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.7.0")
    androidTestImplementation("androidx.fragment:fragment-testing:1.8.6")
    debugImplementation("androidx.fragment:fragment-testing-manifest:1.8.6")

    // Firebase BoM — manages all Firebase library versions
    implementation(platform("com.google.firebase:firebase-bom:34.11.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    implementation("com.google.firebase:firebase-messaging")

    // Image loading
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // QR Code Scanning & Generation
    implementation(libs.zxing.android.embedded)
}
tasks.withType<Test> {
    systemProperty("net.bytebuddy.experimental", "true")
}

// Generates Javadoc for project sources only.
// Run with:  ./gradlew generateJavadoc
// Output:    app/build/docs/generateJavadoc/
//
// DO NOT use Android Studio's "Tools > Generate Javadoc" menu — it includes
// Android SDK sources (android-36/) and library source jars, both of which contain
// internal proto imports that are not shipped in the public SDK and cause compile errors.
tasks.register<Javadoc>("generateJavadoc") {
    // Build/compile first so generated classes and resolved classpath are available.
    dependsOn("assembleDebug")
    val debugJavaCompile = tasks.named<JavaCompile>("compileDebugJavaWithJavac")
    dependsOn(debugJavaCompile)

    // Only scan the project's own hand-written Java files.
    source = fileTree("src/main/java")
    exclude("**/.gitkeep")

    // Classpath: Android boot classes + the exact classpath used by compileDebugJavaWithJavac
    // + compiled project classes (R/BuildConfig/etc.).
    //
    // Using JavaCompile's resolved classpath avoids Javadoc symbol errors for AndroidX/Firebase
    // that can occur when passing raw AAR-based configurations directly.
    classpath = files(android.bootClasspath) +
            debugJavaCompile.get().classpath +
            files(debugJavaCompile.get().destinationDirectory)

    (options as StandardJavadocDocletOptions).apply {
        // -Xdoclint:none suppresses HTML/tag lint; errors=false means missing symbols are warnings.
        addStringOption("Xdoclint:none", "-quiet")
        encoding = "UTF-8"
    }

    // Never abort the build over Javadoc warnings.
    isFailOnError = false
}
