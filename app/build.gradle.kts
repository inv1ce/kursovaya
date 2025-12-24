plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.carcost"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.carcost"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Добавляем векторные иконки
        vectorDrawables {
            useSupportLibrary = true
        }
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

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
        compose = true // ✅ Добавляем поддержку Compose
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.4"
    }

    // Добавляем packagingOptions
    packagingOptions {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE.md"
            excludes += "META-INF/LICENSE-notice.md"
        }
    }
}

dependencies {
    // ✅ ОСНОВНЫЕ ЗАВИСИМОСТИ ANDROIDX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.appcompat)

    // ✅ JETPACK COMPOSE ЗАВИСИМОСТИ (оставляем, так как у вас есть Compose файлы)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // ✅ ТЕСТИРОВАНИЕ
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // ✅ COMPOSE ТЕСТЫ
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // ✅ ОСНОВНЫЕ ЗАВИСИМОСТИ (View-based UI)
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.9.0")
    implementation("androidx.fragment:fragment-ktx:1.6.1")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // Navigation
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")

    // Retrofit для API
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.11.0")

    // Корутины
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")

    // Камера (CameraX) - используем стабильные версии
    implementation("androidx.camera:camera-core:1.2.3")
    implementation("androidx.camera:camera-camera2:1.2.3")
    implementation("androidx.camera:camera-lifecycle:1.2.3")
    implementation("androidx.camera:camera-view:1.2.3")

    // Разрешения
    implementation("com.guolindev.permissionx:permissionx:1.7.1")

    // ✅ ИСПРАВЛЕННЫЕ ЗАВИСИМОСТИ C JITPACK:
    // Графики (MPAndroidChart) - упрощенная версия без exclude
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Загрузка изображений
    implementation("com.github.bumptech.glide:glide:4.15.1")
    annotationProcessor("com.github.bumptech.glide:compiler:4.15.1")

    // ✅ File Picker (исправленная версия)
    implementation("com.github.dhaval2404:imagepicker:2.1")

    // SwipeRefreshLayout
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // CardView
    implementation("androidx.cardview:cardview:1.0.0")

    // 🔥 Для создания PDF
    implementation ("com.itextpdf:itext7-core:7.2.5")
    implementation ("androidx.core:core-ktx:1.12.0")
    implementation ("com.itextpdf:font-asian:7.2.5")

    // 🔥 Для работы с файлами и разрешениями
    implementation ("androidx.activity:activity-ktx:1.8.0")
    implementation ("androidx.fragment:fragment-ktx:1.6.2")

    // 🔥 Для красивых диалогов
    implementation ("com.google.android.material:material:1.11.0")
}

// ✅ ДОБАВЛЯЕМ В НАСТРОЙКУ ВЕРСИЙ LIBRARIES (файл libs.versions.toml если есть)
// Если нет libs.versions.toml, можно использовать прямые зависимости:
dependencies {
    // Альтернативные зависимости если есть конфликты:

    // Если MPAndroidChart не работает, можно временно закомментировать:
    // implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // И использовать альтернативу или удалить графики пока:
    // implementation("com.github.imaNNeoFighT:mpchart:1.0.0") // альтернатива
}