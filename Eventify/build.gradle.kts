// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    dependencies {
        // This is the "Old Reliable" way to load Google Services
        classpath("com.google.gms:google-services:4.4.1")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}