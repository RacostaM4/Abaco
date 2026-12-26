# Keep kotlinx.serialization generated serializers for Cifra domain models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.noctuasilens.calculadora.domain.model.**$$serializer { *; }
-keepclassmembers class com.noctuasilens.calculadora.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.noctuasilens.calculadora.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
