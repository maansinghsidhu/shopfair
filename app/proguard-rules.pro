# ShopFair R8 Full-Mode Keep Rules

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Kotlin Serialization models (AI JSON responses, Cloud Sync, Quote payloads)
-keepattributes SourceFile,LineNumberTable
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.northfield.shopfair.domain.**$$serializer { *; }
-keepclassmembers class com.northfield.shopfair.domain.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.shopfair.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.shopfair.data.remote.**$$serializer { *; }
-keepclassmembers class com.northfield.shopfair.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.shopfair.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>(...);
}

# Play Billing v8
-keep class com.android.billingclient.api.** { *; }

# Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Firebase AI / Auth / Firestore
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keepclassmembers class com.northfield.shopfair.data.remote.** { *; }

# Glance AppWidget
-keep class com.northfield.shopfair.widget.** { *; }
