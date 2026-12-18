# Proguard / R8 rules for Page Weaver

# Keep PDFBox Android resource loaders & suppress harmless desktop-AWT warnings
-keep class com.tom_roush.pdfbox.android.PDFBoxResourceLoader { *; }
-keep class com.tom_roush.fontbox.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn com.tom_roush.fontbox.**
-dontwarn org.bouncycastle.**

# MLKit Text & Document Scanner rules for R8 full mode (AGP 9.x)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_bundled_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_docscan_ui.** { *; }
-keep class com.google.android.gms.dynamite.** { *; }
-keep class com.google.android.libraries.vision.visionkit.** { *; }
-keep class com.google.android.odml.image.** { *; }
-keep @com.google.android.gms.common.util.DynamiteApi class * { *; }
-keep @com.google.android.gms.common.annotation.KeepForSdk class * { *; }
-keep @com.google.android.gms.common.annotation.KeepName class * { *; }
-keep @com.google.android.apps.common.proguard.UsedByNative class * { *; }
-keepclassmembers class * {
    @com.google.android.gms.common.util.RetainForClient *;
    @com.google.android.apps.common.proguard.UsedByNative *;
}
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.mlkit.**
-dontwarn com.google.android.gms.internal.**
-dontwarn com.google.android.libraries.vision.**

# Preserve @Keep annotated symbols when explicitly marked
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

