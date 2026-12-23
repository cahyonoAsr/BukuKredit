# BukuKredit Release R8 Optimization & Safe Keep Rules
# Menjaga model Firestore, MMKV, Coroutines & Compose tetap aman saat R8 shrinking/obfuscation aktif.

-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

# 1. Pertahankan semua data model Firestore & serialisasi (@Keep, @DocumentId, @ServerTimestamp, @IgnoreExtraProperties)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
    @com.google.firebase.firestore.DocumentId *;
    @com.google.firebase.firestore.PropertyName *;
    @com.google.firebase.firestore.ServerTimestamp *;
    @com.google.firebase.firestore.Exclude *;
}
-keep class com.bukukredit.bukukredit.data.model.** { *; }
-keep class com.bukukredit.bukukredit.data.preferences.** { *; }

# 2. Firebase & Google Play Services (Firestore, Auth, Messaging, Remote Config, App Check)
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn org.bouncycastle.**
-dontwarn javax.annotation.**
-dontwarn io.grpc.**

# 3. Kotlin Coroutines & Serialization safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# 4. AndroidX Credentials, Biometric & Compose
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.biometric.** { *; }

# 5. Pertahankan model pengaturan & serialisasi util/service untuk R8 full mode
-keep class com.bukukredit.bukukredit.util.MasterSecurityPreferences { *; }
-keep class com.bukukredit.bukukredit.service.AppSoundPreferences { *; }
-keep class com.bukukredit.bukukredit.service.SoundPackPreset { *; }
-keep class com.bukukredit.bukukredit.service.SoundClip { *; }
-keep class com.bukukredit.bukukredit.service.PrinterSettings { *; }
-keep class com.bukukredit.bukukredit.service.BackupBundle { *; }
-keep class com.bukukredit.bukukredit.service.SdCardBackupPreferences { *; }

# 6. Strip verbose & debug Log calls in Release/R8 builds untuk kecepatan runtime & keamanan
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# 7. Tencent MMKV native JNI bridge (memory-mapped key-value storage)
-keep class com.tencent.mmkv.** { *; }
-dontwarn com.tencent.mmkv.**
