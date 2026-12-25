# Play Store release ProGuard/R8 rules for Rabitar

# 1. Preserve annotations, generic signatures, nested metadata, and readable stack traces
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# 2. Rabitar data models, enums, Keep annotations, and Firestore @PropertyName fields
-keep class com.rabitar.app.data.model.** { *; }
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
}

# 3. Gson defensive rules (for transitive and Phase 2B usage without breaking R8 if absent)
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn com.google.gson.**

# 4. Kotlin Coroutines service loaders and runtime safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# 5. AndroidX, Compose, and Keystore rely on bundled SDK/consumer ProGuard rules.
