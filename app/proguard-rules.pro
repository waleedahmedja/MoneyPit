# Room, Compose, DataStore and kotlinx.serialization ship their own consumer rules.
# The rules below are extra insurance for the one thing that only breaks in a RELEASE build:
# reading and writing backup files. QA_CHECKLIST.md asks for an export + restore on the release APK.

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Backup file models (kotlinx.serialization): keep their generated serializers and companions.
-keepclassmembers class com.waleedahmedja.moneypit.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.waleedahmedja.moneypit.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.waleedahmedja.moneypit.data.backup.**$$serializer { *; }

# Enums are stored and read by name (Room, settings, backup files).
-keepclassmembers enum com.waleedahmedja.moneypit.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
