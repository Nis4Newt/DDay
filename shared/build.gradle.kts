import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

room {
    // DB 구조(스키마) 변경 이력을 JSON으로 남기는 위치. 나중에 DB 마이그레이션에 쓰이므로 git에 포함한다.
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    // 공용 리소스(composeResources 폴더의 폰트)를 코드에서 부르는 Res 클래스의 패키지
    packageOfResClass = "com.wandoo.dday.resources"
}

kotlin {
    android {
        namespace = "com.wandoo.dday.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        androidMain.dependencies {
            // 미리보기(Preview) 도구 ui-tooling은 여기 넣지 않는다. implementation으로 넣으면 출시 앱에도 들어간다.
            // 앱 모듈(androidApp)의 debugImplementation으로 디버그 빌드에만 들어간다. (#8)
            // Android 메인(UI) 스레드용 코루틴. ViewModel의 viewModelScope가 사용한다.
            implementation(libs.kotlinx.coroutines.android)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
        }
    }
}

dependencies {
    // Room 코드 생성기(KSP). 타깃별로 추가하며, 지금은 Android 타깃만 있다. iOS를 추가하면 kspIos* 도 같이 추가해야 한다.
    add("kspAndroid", libs.androidx.room.compiler)
    androidRuntimeClasspath(libs.compose.uiTooling)
}
