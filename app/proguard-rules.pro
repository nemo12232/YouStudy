# Preserve Kotlin metadata & annotations needed by kotlinx.serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# kotlinx.serialization (content.json parsing)
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ru.shpargalka.grade8.data.model.**$$serializer { *; }
-keepclassmembers class ru.shpargalka.grade8.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class ru.shpargalka.grade8.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class ru.shpargalka.grade8.data.model.** { *; }

# Keep Jetpack Compose / Haze / DataStore runtime reflection points
-keep class dev.chrisbanes.haze.** { *; }
-dontwarn dev.chrisbanes.haze.**
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Tesseract4Android OCR & Leptonica JNI
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keepclassmembers class * {
    native <methods>;
}

# MediaPipe Tasks & GenAI (LlmInference)
-keep class com.google.mediapipe.** { *; }
-keep class * implements com.google.mediapipe.** { *; }
-keepclassmembers class com.google.mediapipe.**$$ExternalSyntheticLambda* { *; }
-keep class com.google.mediapipe.proto.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { *; }
-keep class com.google.common.flogger.** { *; }
-keepclassmembers class com.google.common.flogger.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.common.flogger.**

# ML Kit keep rules (if used or linked transitively)
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# Coroutines & Serialization safety
-dontwarn kotlinx.coroutines.**
-dontwarn java.lang.invoke.StringConcatFactory
