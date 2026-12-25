package com.example.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.feature.cart.data.local.CartDao
import com.example.feature.cart.data.local.CartItemEntity
import com.example.feature.beautyprofile.data.local.BeautyProfileDao
import com.example.feature.beautyprofile.data.local.BeautyProfileEntity
import com.example.feature.product.data.local.FavoriteDao
import com.example.feature.product.data.local.FavoriteEntity

@Database(
    entities = [
        CartItemEntity::class,
        BeautyProfileEntity::class,
        FavoriteEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao
    abstract fun beautyProfileDao(): BeautyProfileDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Adds the SKU without losing the cart or favorites. */
        private val ADD_SKU = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cart_items ADD COLUMN sku TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE favorites ADD COLUMN sku TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "safsafah_database"
                )
                .addMigrations(ADD_SKU)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
