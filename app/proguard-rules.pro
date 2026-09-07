# Keep kotlinx.serialization generated serializers
-keepclassmembers class com.veyra.launcher.** {
    *** Companion;
}
-keepclasseswithmembers class com.veyra.launcher.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile