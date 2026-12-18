# Retain generic signatures and runtime annotations required by Retrofit & Gson
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Retrofit 2.9 + R8 full mode: preserve generic type arguments on suspend Continuation, Call, and Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response

# Gson models & TypeTokens (many DTO fields rely on Java field names without @SerializedName)
-keep class ir.azanten.app.data.remote.dto.** { *; }
-keep class ir.azanten.app.data.remote.api.** { *; }
-keep class ir.azanten.app.data.local.LocalPlaybackEntry { *; }
-keep class ir.azanten.app.domain.model.** { *; }
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

# Preserve Parcelize / Parcelable creators
-keepclassmembers class * implements android.os.Parcelable {
    static ** CREATOR;
}

# Strip debug Log.d / Log.v calls in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}