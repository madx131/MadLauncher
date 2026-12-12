plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.madlauncher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.madlauncher"
        minSdk = 26
        targetSdk = 35
        versionCode = 539
        versionName = "0.9.217.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Phone ABIs only — drop emulator x86 translate/native fat from the APK.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
        // AI Assistant local models: llama.cpp (submodule) built for arm64; 32-bit gets a stub.
        externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_STL=c++_shared", "-DCMAKE_BUILD_TYPE=Release")
            }
        }
        val publicApk = (findProperty("MAD_PUBLIC_APK") as? String)?.equals("true", ignoreCase = true) == true
        val repoToken = if (publicApk) {
            ""
        } else {
            run {
                val fromProp = findProperty("MAD_REPO_TOKEN") as? String
                if (fromProp != null) return@run fromProp.trim()
                val f = rootProject.file("local.properties")
                if (!f.exists()) return@run ""
                f.readLines()
                    .map { it.trim() }
                    .firstOrNull { it.startsWith("MAD_REPO_TOKEN=") }
                    ?.substringAfter("=")
                    ?.trim()
                    .orEmpty()
            }
        }
        val shareUrl = run {
            val fromProp = (findProperty("MAD_SHARE_APK_URL") as? String)?.trim().orEmpty()
            if (fromProp.isNotEmpty()) return@run fromProp
            val f = rootProject.file("local.properties")
            if (!f.exists()) return@run ""
            f.readLines()
                .map { it.trim() }
                .firstOrNull { it.startsWith("MAD_SHARE_APK_URL=") }
                ?.substringAfter("=")
                ?.trim()
                .orEmpty()
        }
        buildConfigField(
            "String",
            "MAD_REPO_TOKEN",
            "\"${repoToken.replace("\\", "\\\\").replace("\"", "\\\"")}\"",
        )
        buildConfigField(
            "String",
            "MAD_SHARE_APK_URL",
            "\"${shareUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"",
        )
        // Distributor builds only (token present). Public APKs: -PMAD_PUBLIC_APK=true
        buildConfigField("boolean", "SHOW_APK_SHARE", (!publicApk && repoToken.isNotEmpty()).toString())
    }

    flavorDimensions += "product"
    productFlavors {
        create("launcher") {
            dimension = "product"
            isDefault = true
            applicationId = "com.madlauncher"
            buildConfigField("boolean", "ACTION_BOX_APP", "false")
            buildConfigField("boolean", "MAD_TOOLS_APP", "false")
        }
        create("actionbox") {
            dimension = "product"
            applicationId = "com.madlauncher.actionbox"
            buildConfigField("boolean", "ACTION_BOX_APP", "true")
            buildConfigField("boolean", "MAD_TOOLS_APP", "false")
        }
        create("madtools") {
            dimension = "product"
            applicationId = "com.madlauncher.madtools"
            buildConfigField("boolean", "ACTION_BOX_APP", "false")
            buildConfigField("boolean", "MAD_TOOLS_APP", "true")
        }
    }

    signingConfigs {
        create("madDebug") {
            storeFile = rootProject.file("keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("madDebug")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("madDebug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // llama.cpp picks its CPU backend by dlopen() from nativeLibraryDir, so libs must be extracted.
        jniLibs {
            useLegacyPackaging = true
        }
    }
    ndkVersion = "27.2.12479018"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

tasks.register<Copy>("syncLangPacks") {
    val dest = file("src/main/assets/lang")
    doFirst {
        dest.listFiles()?.forEach { packed ->
            val keep = packed.name == "heb.json" || packed.name == "rus.json" ||
                packed.name == "heb.commands.json" || packed.name == "rus.commands.json" ||
                packed.name == "README.txt"
            if (!keep) packed.delete()
        }
    }
    from(rootProject.file("Lang")) {
        include("heb.json", "rus.json", "heb.commands.json", "rus.commands.json", "README.txt")
        exclude("eng.json", "en.json", "download-ids.json")
    }
    into(dest)
    onlyIf { rootProject.file("Lang").isDirectory }
}

tasks.register("syncAndroidLang") {
    val langDir = rootProject.file("Lang")
    val stringsFile = file("src/main/res/values/strings.xml")
    val targets = mapOf(
        "heb.json" to file("src/main/res/values-he/strings.xml"),
        "rus.json" to file("src/main/res/values-ru/strings.xml"),
    )
    inputs.file(stringsFile)
    targets.forEach { (json, out) ->
        inputs.file(File(langDir, json))
        outputs.file(out)
    }
    onlyIf { langDir.isDirectory }
    doLast {
        val english = linkedMapOf<String, String>()
        val nameRe = Regex("""<string name="([^"]+)">""")
        var openName: String? = null
        val buf = StringBuilder()
        stringsFile.readLines().forEach { line ->
            val pending = openName
            if (pending == null) {
                val match = nameRe.find(line) ?: return@forEach
                val close = line.indexOf("</string>")
                if (close >= 0) {
                    val start = line.indexOf('>', line.indexOf(match.value)) + 1
                    english[match.groupValues[1]] = line.substring(start, close)
                } else {
                    openName = match.groupValues[1]
                    buf.append(line.substring(line.indexOf('>') + 1))
                }
            } else if (line.contains("</string>")) {
                val close = line.indexOf("</string>")
                buf.append('\n').append(line.substring(0, close))
                english[pending] = buf.toString()
                buf.clear()
                openName = null
            } else {
                buf.append('\n').append(line)
            }
        }
        fun placeholders(text: String): List<String> {
            val decoded = text
                .replace("\\'", "'")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&apos;", "'")
            return Regex("""%(?:\d+\$)?[a-zA-Z]|%%""").findAll(decoded).map { it.value }.toList()
        }
        fun xmlText(text: String): String = buildString {
            val source = text.replace("\r\n", "\n")
            if (source.startsWith("@") || source.startsWith("?")) append('\\')
            source.forEach { ch ->
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '\'' -> append("\\'")
                    '\n' -> append("\\n")
                    else -> append(ch)
                }
            }
        }
        val slurper = groovy.json.JsonSlurper()
        targets.forEach target@{ (jsonName, out) ->
            val jsonFile = File(langDir, jsonName)
            if (!jsonFile.isFile) return@target
            @Suppress("UNCHECKED_CAST")
            val pack = slurper.parse(jsonFile) as Map<String, Any?>
            out.parentFile.mkdirs()
            out.writeText(buildString {
                append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")
                english.forEach string@{ (name, en) ->
                    val translated = pack[name] as? String ?: return@string
                    if (translated.isBlank()) return@string
                    if (placeholders(en) != placeholders(translated)) return@string
                    append("    <string name=\"").append(name).append("\">")
                    append(xmlText(translated))
                    append("</string>\n")
                }
                append("</resources>\n")
            })
        }
    }
}

tasks.named("preBuild") {
    dependsOn("syncLangPacks", "syncAndroidLang")
}

fun archiveVersionedApk(product: String, apk: File) {
    val version = android.defaultConfig.versionName ?: "unknown"
    val dir = rootProject.file("versions")
    dir.mkdirs()
    dir.listFiles()
        ?.filter { it.isFile && it.name.startsWith("$product-") && it.name.endsWith("-latest.apk") }
        ?.forEach { latest ->
            val demoted = File(dir, latest.name.removeSuffix("-latest.apk") + ".apk")
            if (demoted.exists()) demoted.delete()
            latest.renameTo(demoted)
        }
    if (apk.exists()) {
        apk.copyTo(File(dir, "$product-$version-latest.apk"), overwrite = true)
    }
}

android.applicationVariants.configureEach {
    val apkFile = outputs.first().outputFile
    val pack = packageApplicationProvider
    when (name) {
        "launcherDebug" -> {
            val copy = tasks.register<Copy>("syncLauncherDebugApk") {
                dependsOn(pack)
                from(apkFile.parentFile)
                include(apkFile.name)
                into(layout.buildDirectory.dir("outputs/apk/debug"))
                rename { "app-debug.apk" }
            }
            val archive = tasks.register("archiveLauncherDebugApk") {
                dependsOn(copy)
                doLast {
                    val synced = rootProject.file("app/build/outputs/apk/debug/app-debug.apk")
                    archiveVersionedApk("MAD", if (synced.exists()) synced else apkFile)
                }
            }
            assembleProvider.configure { finalizedBy(copy, archive) }
        }
        "actionboxDebug" -> {
            val archive = tasks.register("archiveActionboxDebugApk") {
                dependsOn(pack)
                doLast { archiveVersionedApk("ActionBox", apkFile) }
            }
            assembleProvider.configure { finalizedBy(archive) }
        }
        "madtoolsDebug" -> {
            val archive = tasks.register("archiveMadtoolsDebugApk") {
                dependsOn(pack)
                doLast { archiveVersionedApk("MADTools", apkFile) }
            }
            assembleProvider.configure { finalizedBy(archive) }
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Translate uses !gt / LiveRates web + Translate apps — no on-device ML Kit (~60MB .so).
    implementation("com.google.zxing:core:3.5.3")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    // Real org.json for JVM unit tests (android.jar only has stubs).
    testImplementation("org.json:json:20240303")
    androidTestImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
