# BukuKredit Advanced Release R8 Optimization & Safe Keep Rules
# Full-Mode R8 optimization dengan shrinking, obfuscation, repacking & log stripping agresif
# namun tetap menjaga Firestore, MMKV, Coroutines, Credentials, Biometric & Compose 100% aman.

# 0. Advanced R8 Optimization Directives
-optimizationpasses 5
-allowaccessmodification
-mergeinterfacesaggressively
-repackageclasses 'o'
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault,SourceFile,LineNumberTable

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
-keepclassmembers enum com.bukukredit.bukukredit.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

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

# 6. Strip verbose, debug & info Log calls in Release/R8 builds (simpan w/e untuk diagnostik error)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# 7. Tencent MMKV native JNI bridge (memory-mapped key-value storage)
-keep class com.tencent.mmkv.** { *; }
-dontwarn com.tencent.mmkv.**
