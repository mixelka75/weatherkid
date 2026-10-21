# kotlinx.serialization: сохраняем сгенерированные сериализаторы DTO
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.weatherkid.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
