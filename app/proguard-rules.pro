# kotlinx.serialization ships its own consumer rules; keep our @Serializable config models explicit too.
-keep,includedescriptorclasses class org.arena.easyhome.core.**$$serializer { *; }
-keepclassmembers class org.arena.easyhome.core.** {
    *** Companion;
}
-keepclasseswithmembers class org.arena.easyhome.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Device admin receiver is referenced from the manifest only.
-keep class org.arena.easyhome.platform.EasyHomeAdminReceiver { *; }
