plugins {
    alias(libs.plugins.android.application)
}

// 방 기능(Firebase)의 설정 파일. 커밋하지 않으므로 없으면 Firebase 없이 빌드하고, 앱은 "폰 한 대로 하기"만 쓴다.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.minigames"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.minigames"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
        // 시연 때 나눠 줄 APK. release와 같아서 개발용 테스트 화면(src/debug)이 들어가지 않는다.
        // 서명은 이 컴퓨터의 디버그 키를 써서 따로 키스토어가 필요 없다. 빌드: .\gradlew.bat assembleDemo
        create("demo") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.code.scanner)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
