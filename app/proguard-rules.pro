# R8 untuk rilis. Aturan sengaja konservatif: kode aplikasi (com.example) tidak diubah namanya
# agar refleksi Moshi/Room/Supabase tidak rusak; yang disusutkan adalah pustaka dan sumber daya yang tidak dipakai.
# Uji rilis penuh di perangkat sebelum dibagikan (Kaspa WebView, Supabase, biometrik, Moshi, Room).

-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,*Annotation*
-renamesourcefileattribute SourceFile

-keep class com.example.** { *; }

# Moshi (kode hasil codegen + refleksi Kotlin)
-keep class **JsonAdapter { *; }
-keepclassmembers class * { @com.squareup.moshi.* <methods>; }
-keep @com.squareup.moshi.JsonQualifier @interface *
-dontwarn com.squareup.moshi.**

# Retrofit / OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepclassmembers,allowshrinking,allowobfuscation interface * { @retrofit2.http.* <methods>; }

# Dompet kripto: BouncyCastle, web3j, ZXing (memakai refleksi/JCA)
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
-keep class org.web3j.** { *; }
-dontwarn org.web3j.**
-keep class com.google.zxing.** { *; }
-keep class com.journeyapps.barcodescanner.** { *; }

# Supabase / Ktor / kotlinx.serialization
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class **$$serializer { *; }
-keepclassmembers class * { *** Companion; }
-dontwarn kotlinx.serialization.**

# Credential Manager / Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**

# WebView Kaspa: aset disajikan dari APK, tanpa JavaScript interface
-dontwarn androidx.webkit.**

# SQLCipher: kelas JNI harus dipertahankan (aturan bawaan pustaka ikut, ini hanya pengaman)
-keep class net.zetetic.database.** { *; }
# Keamanan: buang log debug/verbose/info di rilis agar detail transaksi tidak bocor lewat logcat
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
