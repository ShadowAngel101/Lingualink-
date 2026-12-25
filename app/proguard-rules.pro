# ProGuard / R8 Rules for LinguaLink Release Builds

# Keep stack trace line numbers with obfuscated source file name
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Firestore data models annotated with @Keep and their fields/constructors
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.** {
    public <init>(...);
    <fields>;
}

# Keep Firestore & Firebase serialization metadata
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Google Play Billing Library
-keep class com.android.billingclient.api.** { *; }

# Keep Credential Manager / Google ID classes
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
