# Keep JNI callbacks invoked from native C++ engine
-keep class com.neurofocus.ai.nativebridge.NativeEngine { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

# Room entities & DAOs
-keep class com.neurofocus.ai.data.** { *; }
