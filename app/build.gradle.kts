import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.chaquopy)
}

// ---------------------------------------------------------------------------
// Chaquopy 需要一个「构建机上的 Python 3.13」来安装依赖，路径因机器而异，
// 因此不写死在仓库里。查找顺序：
//   1) -PbuildPython=/path/to/python.exe   或   gradle.properties 里的 buildPython
//   2) 环境变量 CHAQUOPY_BUILD_PYTHON
//   3) local.properties 里的 buildPython（该文件不纳入版本管理）
//   4) 兜底 "3.13"：让 Chaquopy 自己在 PATH 中查找同版本解释器
// ---------------------------------------------------------------------------
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

val chaquopyBuildPython: String =
    (project.findProperty("buildPython") as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv("CHAQUOPY_BUILD_PYTHON")?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty("buildPython")?.takeIf { it.isNotBlank() }
        ?: "3.13"

android {
    namespace = "com.cxrunner.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.cxrunner.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 4
        versionName = "1.2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            // Python 3.13 仅支持 64 位 ABI
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

chaquopy {
    defaultConfig {
        version = "3.13"
        buildPython(chaquopyBuildPython)
        pip {
            // 纯 Python 依赖（Chaquopy 会从 PyPI 安装通用 wheel）
            install("requests")
            install("urllib3")
            install("certifi")
            install("chardet")
            install("idna")
            install("beautifulsoup4")
            install("soupsieve")
            install("loguru")
            install("tqdm")
            install("tenacity")
            install("fonttools")
            install("typing_extensions")
            install("httpx")
            install("httpcore")
            install("h11")
            install("sniffio")
            install("anyio")
            // 含原生组件的依赖（Chaquopy 官方仓库已提供 Android wheel）
            install("lxml")
        }
        // pyaes 在 PyPI 上只提供 sdist，已随源码内置在 src/main/python/pyaes
        // openai 依赖 pydantic-core（Rust 扩展），无 Android wheel，
        // 已由 src/main/python/openai.py 轻量替代实现提供兼容接口
    }
}

// ---------------------------------------------------------------------------
// 环境适配：部分 Windows 环境下 os.rmdir 对非空目录同样返回成功，
// Chaquopy 清理依赖头文件时会级联删除整个 ABI 目录并导致构建失败。
// 这里把它的 removedirs 换成"只逐级删除空目录"的安全实现。
// （在正常环境下该补丁是等价的，无副作用）
// ---------------------------------------------------------------------------
fun patchChaquopyPipInstall(buildDir: File) {
    val helper = """
def safe_removedirs(path):
    # 只逐级删除空目录，避免非空目录被误删
    while True:
        try:
            if os.listdir(path):
                return
            os.rmdir(path)
        except OSError:
            return
        head, tail = os.path.split(path)
        if not tail:
            return
        path = head


def safe_renames(src, dst):
    # 等价于 os.renames，但不做源目录的级联清理
    dstdir = os.path.dirname(dst)
    if dstdir and not os.path.exists(dstdir):
        os.makedirs(dstdir)
    os.rename(src, dst)


""".trimIndent() + "\n"
    listOf("debug", "release").forEach { variant ->
        val file = File(buildDir, "python/env/$variant/Lib/site-packages/chaquopy/pip_install.py")
        if (file.exists()) {
            var text = file.readText()
            if (!text.contains("safe_removedirs")) {
                text = text.replace(
                    "os.removedirs(dirname(path))",
                    "safe_removedirs(dirname(path))"
                )
                text = text.replace(
                    "    os.renames(src, dst)",
                    "    safe_renames(src, dst)"
                )
                text = text.replace(
                    "def remove(path, remove_empty_dirs=False):",
                    helper + "def remove(path, remove_empty_dirs=False):"
                )
                file.writeText(text)
                println("已为 $variant 打上 Chaquopy 目录清理安全补丁")
            }
        }
    }
}

tasks.matching {
    it.name.startsWith("installDebugPythonRequirements") ||
            it.name.startsWith("installReleasePythonRequirements")
}.configureEach {
    doFirst {
        patchChaquopyPipInstall(layout.buildDirectory.get().asFile)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
