package com.northfield.shopfair.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [EstimateEntity::class, EstimateLineEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ShopFairDatabase : RoomDatabase() {
    abstract fun estimateDao(): EstimateDao

    companion object {
        @Volatile
        private var instance: ShopFairDatabase? = null

        fun getInstance(context: Context): ShopFairDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShopFairDatabase::class.java,
                    "shopfair.db",
                ).build().also { instance = it }
            }
        }
    }
}
