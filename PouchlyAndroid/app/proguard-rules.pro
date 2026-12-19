# Preserve kotlinx.serialization metadata
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.pouchly.app.**$$serializer { *; }
-keepclassmembers class com.pouchly.app.** { *** Companion; }

# Preserve OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Preserve Room entities & migrations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# Preserve Hilt WorkManager workers
-keep class com.pouchly.app.data.worker.** { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Preserve AndroidX Security Crypto
-keep class androidx.security.crypto.** { *; }
-dontwarn com.google.errorprone.annotations.**
