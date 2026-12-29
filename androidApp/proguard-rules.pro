# Kotlinx Serialization (Compose Navigation @Serializable routes + Ktor DTOs + JSON backup)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.alirahimi.flashcard.**$$serializer { *; }
-keepclassmembers class com.alirahimi.flashcard.** {
    *** Companion;
}
-keepclasseswithmembers class com.alirahimi.flashcard.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# SQLDelight
-keep class com.alirahimi.flashcard.db.** { *; }

# Koin DI
-keep class com.alirahimi.flashcard.**Module* { *; }

# WorkManager Workers
-keep class com.alirahimi.flashcard.core.data.reminder.DailyReviewReminderWorker { *; }

# Ktor / OkHttp
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
