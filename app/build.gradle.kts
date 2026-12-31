plugins { id("com.android.application") version "8.7.3" }
android {
 namespace = "personal.jarvis"
 compileSdk = 35
 defaultConfig { applicationId = "personal.jarvis"; minSdk = 33; targetSdk = 34; versionCode = 5; versionName = "0.5" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
 implementation("com.alphacephei:vosk-android:0.3.47")
 implementation("androidx.activity:activity:1.9.3")
 implementation("androidx.camera:camera-core:1.4.1")
 implementation("androidx.camera:camera-camera2:1.4.1")
 implementation("androidx.camera:camera-lifecycle:1.4.1")
 implementation("androidx.camera:camera-view:1.4.1")
}
