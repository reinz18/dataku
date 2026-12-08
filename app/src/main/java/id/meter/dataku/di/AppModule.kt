package id.meter.dataku.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.meter.dataku.data.AppDb
import id.meter.dataku.data.MIGRATION_1_2
import id.meter.dataku.data.MIGRATION_2_3
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun db(@ApplicationContext c: Context): AppDb =
        Room.databaseBuilder(c, AppDb::class.java, "dataku.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides fun usage(db: AppDb) = db.usage()
    @Provides fun plan(db: AppDb) = db.plan()
    @Provides fun appPolicy(db: AppDb) = db.appPolicy()
    @Provides fun mode(db: AppDb) = db.mode()
}
