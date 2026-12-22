-dontwarn android.app.StatusBarManager

# Reflection helpers and JSON models
-keep class com.gathin.phonehome.util.** { *; }
-keepclassmembers class com.gathin.phonehome.data.model.** { *; }

# Readable crash traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
