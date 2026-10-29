# Keep Room Database and DAOs
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keep class com.vinyasvastha.opdmemory.data.entity.** { *; }
-keep class com.vinyasvastha.opdmemory.data.model.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public *;
}

# Keep Coil image loader
-keep class coil.** { *; }
-dontwarn coil.**

# Keep Google Play Services Auth
-keep class com.google.android.gms.auth.** { *; }
-dontwarn com.google.android.gms.auth.**
