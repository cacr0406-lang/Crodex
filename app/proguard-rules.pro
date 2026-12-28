# Keep Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.crodex.app.**$$serializer { *; }
-keepclassmembers class com.crodex.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.crodex.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
