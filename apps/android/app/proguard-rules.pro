# Project-specific R8 rules. AndroidX, Retrofit, OkHttp, and Glide ship their
# own consumer rules; Gson relies on reflection and needs explicit keeps.

# Gson reads and writes fields reflectively and uses generic signatures.
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes InnerClasses,EnclosingMethod

# Wire DTOs are deserialized directly by Gson: keep their names and fields.
-keep class com.techdaily.app.data.remote.ApiDtos$* { *; }
-keep class com.techdaily.app.data.remote.ApiDtos { *; }

-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Keep enum values intact when they are serialized by name.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
