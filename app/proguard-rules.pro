# Preserve line numbers and hide source file names for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Kotlin metadata and runtime annotations used by Compose and Room
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}

# Room Database, Entities, DAOs, and generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.TrainingDatabase_Impl { *; }
-keep class com.example.data.TrainingDao_Impl { *; }
-keepclassmembers class androidx.room.** { *; }
-dontwarn androidx.room.paging.**

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep app data models and ViewModel constructor for reflection by ViewModelProvider
-keep class com.example.data.** { *; }
-keep class com.example.viewmodel.TrainingViewModel {
    public <init>(android.app.Application);
}

# Android AudioTrack / Vibrator / DatePicker safety
-keepclassmembers class com.example.util.SoundAndHaptics { *; }

# Keep ProfileInstaller initializer
-keep class androidx.profileinstaller.** { *; }
