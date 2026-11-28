import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.leordou.studio"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.leordou.studio"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}


// Decode the checked-in artwork during the Android build.
tasks.register("decodeBrandAssets") {
    doLast {
        val assets = file("src/main/assets")
        val drawableDir = file("src/main/res/drawable-nodpi")
        val mipmapDir = file("src/main/res/mipmap-nodpi")
        drawableDir.mkdirs()
        mipmapDir.mkdirs()
        Base64.getDecoder().decode(file("$assets/studio_background.jpg.b64").readText().trim())
            .let { file("$drawableDir/studio_background.jpg").writeBytes(it) }
        val launcherBytes = Base64.getDecoder().decode(file("$assets/ic_launcher.jpg.b64").readText().trim())
        file("$mipmapDir/ic_launcher.jpg").writeBytes(launcherBytes)
        file("$drawableDir/ic_launcher_foreground.jpg").writeBytes(launcherBytes)
    }
}
tasks.named("preBuild").configure { dependsOn("decodeBrandAssets") }
