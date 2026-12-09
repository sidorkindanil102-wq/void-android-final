-keep class com.example.void.MainActivity { *; }
-repackageclasses 'a'
-allowaccessmodification
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
-keep class com.google.crypto.tink.** { *; }
