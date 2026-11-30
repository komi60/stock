plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// 개인 주소는 저장소에 넣지 않는다: 빌드할 때 -PstockMapUrl=https://.../p/<토큰> 으로 넘기거나,
// 비워 두면 앱을 처음 열 때 주소를 입력받는다.
val stockMapUrl: String = (project.findProperty("stockMapUrl") as String?) ?: ""

// 배포용(release) APK에 주소가 빠지면 앱이 주소부터 물어보므로, 아예 빌드를 막는다.
gradle.taskGraph.whenReady {
    if (allTasks.any { it.name.startsWith("assemble") && it.name.contains("Release") } && stockMapUrl.isBlank())
        throw GradleException("release 빌드에는 -PstockMapUrl=https://.../p/<토큰> 이 필요합니다")
}

android {
    namespace = "com.komi.stockmap"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.komi.stockmap"
        minSdk = 29
        targetSdk = 35
        versionCode = 19
        versionName = "2.7.1"
        buildConfigField("String", "DEFAULT_URL", "\"$stockMapUrl\"")
    }

    buildFeatures { buildConfig = true }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("STOCKMAP_KEYSTORE") ?: "stockmap.keystore")
            storePassword = System.getenv("STOCKMAP_KEYSTORE_PASSWORD") ?: ""
            keyAlias = "stockmap"
            keyPassword = System.getenv("STOCKMAP_KEYSTORE_PASSWORD") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Robolectric 런타임 jar 를 미리 받아 둔 폴더가 있으면 오프라인으로 사용
            System.getenv("ROBOLECTRIC_DEPS_DIR")?.let { dir ->
                it.systemProperty("robolectric.offline", "true")
                it.systemProperty("robolectric.dependency.dir", dir)
            }
            System.getenv("STOCKMAP_SAMPLE_JSON")?.let { v -> it.environment("STOCKMAP_SAMPLE_JSON", v) }
            listOf("STOCKMAP_RENDER_OUT", "STOCKMAP_QUOTES_JSON", "STOCKMAP_SETUP_OUT", "STOCKMAP_SQUARE_OUT", "STOCKMAP_HIDDEN_OUT", "STOCKMAP_CASHDLG_OUT", "STOCKMAP_E2E_URL", "STOCKMAP_E2E_OUT", "STOCKMAP_MARKET_JSON", "STOCKMAP_TICKER_OUT", "STOCKMAP_MARKETUI_OUT", "STOCKMAP_SHOT_H").forEach { k ->
                System.getenv(k)?.let { v -> it.environment(k, v) }
            }
        }
    }
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.work:work-testing:2.9.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
