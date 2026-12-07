-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.leicamod.camera.data.model.** { *; }
-keep class com.leicamod.camera.exif.** { *; }
-keep class com.leicamod.camera.frame.** { *; }
-keep class com.leicamod.camera.lut.** { *; }

# CameraX & Camera2 Interop
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# ExifInterface
-keep class androidx.exifinterface.media.ExifInterface { *; }
