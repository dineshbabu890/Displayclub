# Keep libsu RootService & AIDL binders
-keep class com.dinesh.foldcolorlab.root.SurfaceFlingerRootService { *; }
-keep class com.dinesh.foldcolorlab.root.ISurfaceFlingerControl** { *; }
-keep class com.topjohnwu.superuser.** { *; }

# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.dinesh.foldcolorlab.data.**$$serializer { *; }
-keepclassmembers class com.dinesh.foldcolorlab.data.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.dinesh.foldcolorlab.color.**$$serializer { *; }
-keepclassmembers class com.dinesh.foldcolorlab.color.** {
    *** Companion;
}
