// حزمة أيقونات صغيرة للتجربة بس (ما توصل لأحد)
plugins { id("com.android.application") }
android {
    namespace = "test.abunawaf.pack"
    compileSdk = 35
    defaultConfig { applicationId = "test.abunawaf.pack"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "1" }
    lint { abortOnError = false; checkReleaseBuilds = false }
}
