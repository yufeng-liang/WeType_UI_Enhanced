@file:Suppress("UnstableApiUsage")

import java.util.Properties

plugins {
    id("com.android.application")
    id("kotlin-android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    compileSdkVersion("android-37.2")
    namespace = "com.xposed.wetypehook"

    // 本地 release 签名：凭据放在仓库根 keystore.properties（已被 .gitignore 忽略）。
    // 文件不存在时 release 保持未签名，不影响其他人的构建。
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) {
            keystorePropsFile.inputStream().use { load(it) }
        }
    }
    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    defaultConfig {
        applicationId = "com.xposed.wetypehook"
        minSdk = 31
        targetSdk = 37
        // 冲突合入上游版本 bump 提交时保留 fork 自己的版本号，版本 bump 单独提交（见 RELEASE.md）。
        versionCode = 46
        versionName = "1.31.0.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles("proguard-rules.pro")
            if (keystorePropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    buildFeatures {
        compose = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging {
        resources {
            merges += "META-INF/xposed/*"
            excludes += arrayOf("kotlin/**", "google/**", "**.bin")
        }
    }
    androidResources {
        // Let Android memory-map SF Pro instead of decompressing it for each axis variant.
        noCompress += "sf_pro.ttf"
    }
    applicationVariants.all {
        val outputFileName = "WeType_UI_Enhanced-${versionName}_${buildType.name}.apk"
        outputs.all {
            val output = this as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output?.outputFileName = outputFileName
        }
    }
    dependenciesInfo {
        includeInApk = false
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // 上游 HostPreferencesFileTest 在 JVM 单测需要 XmlPullParser 实现
    testImplementation("net.sf.kxml:kxml2:2.3.0")
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.foundation:foundation-android:1.13.1")
    implementation("androidx.compose.ui:ui-android:1.13.1")
    implementation("androidx.compose.ui:ui-graphics-android:1.13.1")
    implementation("androidx.compose.ui:ui-text-android:1.13.1")
    val miuixVersion = "0.9.5-rc08"
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-glass-android:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol-android:$miuixVersion")
    implementation("io.github.kyant0:capsule:2.1.4")
    implementation("org.luckypray:dexkit:2.3.1")
    // 剪贴板搜索：TinyPinyin 轻量拼音（原坐标 com.github.promeg:tinypinyin:2.0.3 已不可用，改用同源 MavenCentral 坐标）
    implementation("io.github.biezhi:TinyPinyin:2.0.3.RELEASE")
}
