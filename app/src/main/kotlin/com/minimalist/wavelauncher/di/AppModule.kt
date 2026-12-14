package com.minimalist.wavelauncher.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.minimalist.wavelauncher.data.local.db.AppMetadataDao
import com.minimalist.wavelauncher.data.local.db.NotificationSummaryDao
import com.minimalist.wavelauncher.data.local.db.PopupFolderDao
import com.minimalist.wavelauncher.data.local.db.QuickNoteDao
import com.minimalist.wavelauncher.data.local.db.WaveDatabase
import com.minimalist.wavelauncher.data.local.db.WidgetStackDao
import com.minimalist.wavelauncher.data.repository.AppRepositoryImpl
import com.minimalist.wavelauncher.data.repository.FolderAndWidgetRepositoryImpl
import com.minimalist.wavelauncher.data.repository.SettingsRepositoryImpl
import com.minimalist.wavelauncher.domain.repository.AppRepository
import com.minimalist.wavelauncher.domain.repository.FolderAndWidgetRepository
import com.minimalist.wavelauncher.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE widget_stack_entries ADD COLUMN containerStyle TEXT NOT NULL DEFAULT 'GLASS'")
            db.execSQL("ALTER TABLE widget_stack_entries ADD COLUMN cornerRadiusDp INTEGER NOT NULL DEFAULT 22")
            db.execSQL("ALTER TABLE widget_stack_entries ADD COLUMN paddingDp INTEGER NOT NULL DEFAULT 4")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `quick_notes` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `text` TEXT NOT NULL,
                    `isDone` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    @Provides
    @Singleton
    fun provideWaveDatabase(@ApplicationContext context: Context): WaveDatabase {
        return Room.databaseBuilder(
            context,
            WaveDatabase::class.java,
            "wave_launcher.db"
        )
            .addMigrations(MIGRATION_1_2)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideAppMetadataDao(db: WaveDatabase): AppMetadataDao = db.appMetadataDao()

    @Provides
    fun providePopupFolderDao(db: WaveDatabase): PopupFolderDao = db.popupFolderDao()

    @Provides
    fun provideWidgetStackDao(db: WaveDatabase): WidgetStackDao = db.widgetStackDao()

    @Provides
    fun provideNotificationSummaryDao(db: WaveDatabase): NotificationSummaryDao = db.notificationSummaryDao()

    @Provides
    fun provideQuickNoteDao(db: WaveDatabase): QuickNoteDao = db.quickNoteDao()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
        prettyPrint = true
    }

    @Provides
    @Singleton
    fun provideHttpClient(json: Json): HttpClient {
        return HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(10, TimeUnit.SECONDS)
                    readTimeout(12, TimeUnit.SECONDS)
                }
            }
            install(ContentNegotiation) {
                json(json)
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    @Singleton
    abstract fun bindAppRepository(impl: AppRepositoryImpl): AppRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindFolderAndWidgetRepository(impl: FolderAndWidgetRepositoryImpl): FolderAndWidgetRepository
}
