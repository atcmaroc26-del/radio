# Hilt rules
-keep class * extends android.app.Activity
-keep class * extends android.app.Application
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.content.ContentProvider
-keep class * extends androidx.lifecycle.ViewModel
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.work.ListenableWorker

-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod

-keep public class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Room rules
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class * { @androidx.room.PrimaryKey *; }
-keep @androidx.room.Dao interface *
-keep class * implements androidx.room.RoomDatabase
-keep class androidx.room.paging.LimitOffsetPagingSource { *; }

# Media3 rules
-keep class androidx.media3.** { *; }
-keep interface androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Coil rules
-keep class coil.** { *; }
-keep interface coil.** { *; }
-dontwarn coil.**

# Kotlin Coroutines
-keepclassmembers class kotlinx.coroutines.** { *; }
-keep class kotlinx.coroutines.** { *; }

# DataStore
-keep class androidx.datastore.** { *; }

# General Android
-keep class android.support.v4.app.** { *; }
-keep interface android.support.v4.app.** { *; }
-keep class androidx.core.app.** { *; }
-keep interface androidx.core.app.** { *; }

# Hilt Dagger
-keep class dagger.hilt.** { *; }
-keep class com.google.dagger.** { *; }
