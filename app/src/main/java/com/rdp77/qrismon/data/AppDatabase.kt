package com.rdp77.qrismon.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.rdp77.qrismon.domain.DeliveryStatus

@Database(
    entities = [EventEntity::class, DebugNotificationEntity::class, WebhookAttemptEntity::class, HeartbeatLogEntity::class],
    version = 9,
    exportSchema = false,
)
@TypeConverters(AppTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun debugNotificationDao(): DebugNotificationDao
    abstract fun heartbeatLogDao(): HeartbeatLogDao
}

class AppTypeConverters {
    @TypeConverter
    fun deliveryStatusToString(status: DeliveryStatus): String = status.name

    @TypeConverter
    fun stringToDeliveryStatus(value: String): DeliveryStatus = DeliveryStatus.valueOf(value)
}
