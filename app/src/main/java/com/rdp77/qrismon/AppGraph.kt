package io.github.suriyadi15.qrishook

import android.content.Context
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.suriyadi15.qrishook.data.AppDatabase
import io.github.suriyadi15.qrishook.data.DebugNotificationRepository
import io.github.suriyadi15.qrishook.data.EventRepository
import io.github.suriyadi15.qrishook.data.SettingsRepository
import io.github.suriyadi15.qrishook.merchant.QrisNotificationMatcher
import io.github.suriyadi15.qrishook.update.GitHubUpdateChecker
import io.github.suriyadi15.qrishook.webhook.HeartbeatSender
import io.github.suriyadi15.qrishook.webhook.WebhookClient
import io.github.suriyadi15.qrishook.webhook.WebhookDeliveryRunner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object AppGraph {
    @Volatile private var instance: Container? = null

    fun get(context: Context): Container {
        return instance ?: synchronized(this) {
            instance ?: Container(context.applicationContext).also { instance = it }
        }
    }

    class Container(context: Context) {
        val database: AppDatabase = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "qris_hook.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9).build()

        val settingsRepository = SettingsRepository(context)
        val eventRepository = EventRepository(database.eventDao())
        val debugNotificationRepository = DebugNotificationRepository(database.debugNotificationDao())
        val matcher = QrisNotificationMatcher()
        val webhookClient = WebhookClient()
        val webhookDeliveryRunner = WebhookDeliveryRunner(eventRepository, webhookClient)
        val heartbeatSender = HeartbeatSender(context, settingsRepository, webhookClient, database.heartbeatLogDao())
        val updateChecker = GitHubUpdateChecker()
        val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS debug_notification_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    sourcePackage TEXT NOT NULL,
                    sourceApp TEXT NOT NULL,
                    title TEXT NOT NULL,
                    text TEXT NOT NULL,
                    bigText TEXT NOT NULL,
                    postedAtMillis INTEGER NOT NULL,
                    capturedAtMillis INTEGER NOT NULL,
                    payloadJson TEXT NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE qris_events ADD COLUMN senderName TEXT")
            db.execSQL("ALTER TABLE qris_events ADD COLUMN paymentSource TEXT")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE qris_events ADD COLUMN lastResponseCode INTEGER")
            db.execSQL("ALTER TABLE qris_events ADD COLUMN lastResponseMessage TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE qris_events ADD COLUMN lastResponseBody TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE qris_events ADD COLUMN lastWebhookAttemptAtMillis INTEGER")
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE qris_events ADD COLUMN lastWebhookUrl TEXT NOT NULL DEFAULT ''")
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE qris_events ADD COLUMN merchantName TEXT")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `webhook_attempts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `eventId` TEXT NOT NULL,
                    `webhookName` TEXT NOT NULL,
                    `webhookUrl` TEXT NOT NULL,
                    `success` INTEGER NOT NULL,
                    `responseCode` INTEGER,
                    `responseMessage` TEXT NOT NULL,
                    `responseBody` TEXT NOT NULL,
                    `error` TEXT NOT NULL,
                    `attemptedAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`eventId`) REFERENCES `qris_events`(`eventId`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_webhook_attempts_eventId` ON `webhook_attempts` (`eventId`)")
        }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_qris_events_createdAtMillis` ON `qris_events` (`createdAtMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debug_notification_logs_capturedAtMillis` ON `debug_notification_logs` (`capturedAtMillis`)")
            db.execSQL("DROP INDEX IF EXISTS `index_webhook_attempts_eventId`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_webhook_attempts_eventId_attemptedAtMillis` ON `webhook_attempts` (`eventId`, `attemptedAtMillis`)")
        }
    }

    private val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `heartbeat_logs` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `webhookId` TEXT NOT NULL,
                    `webhookName` TEXT NOT NULL,
                    `url` TEXT NOT NULL,
                    `success` INTEGER NOT NULL,
                    `responseCode` INTEGER,
                    `error` TEXT NOT NULL,
                    `listener` INTEGER NOT NULL,
                    `battery` INTEGER NOT NULL,
                    `overlay` INTEGER NOT NULL,
                    `screen` INTEGER NOT NULL,
                    `batt` INTEGER NOT NULL,
                    `sentAtMillis` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_heartbeat_logs_webhookId_sentAtMillis` ON `heartbeat_logs` (`webhookId`, `sentAtMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_heartbeat_logs_sentAtMillis` ON `heartbeat_logs` (`sentAtMillis`)")
        }
    }
}
