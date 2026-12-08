-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

-keep class * extends androidx.work.ListenableWorker { <init>(...); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver

-keepclassmembers class id.meter.dataku.** { *; }

-keep class * implements java.io.Serializable { *; }

-ignorewarnings
