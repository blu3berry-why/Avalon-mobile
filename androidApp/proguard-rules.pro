# R8 rules for the release build. kotlinx.serialization, Ktor and Tink ship consumer rules in
# their jars; this file covers what those leave to the app. Koin needs nothing: its definitions
# are lambdas, not reflection.

# --- kotlinx.serialization -------------------------------------------------------------------
# Keep the generated serializers of every @Serializable class (kmpgen DTOs, nav routes) and the
# companion/`serializer()` lookups the runtime does by name.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    static ** Companion;
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class hu.blu3berry.avalon.**$$serializer { *; }
# Generated API DTOs are only touched through their serializers, but their property names ARE
# the wire format — never let R8 rename or drop them.
-keep class hu.blu3berry.avalon.core.data.generated.** { *; }

# --- Ktor -----------------------------------------------------------------------------------
# Optional JVM-only integrations Ktor references but Android never loads.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn io.ktor.util.debug.**

# --- Tink (androidx.security.crypto) --------------------------------------------------------
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
