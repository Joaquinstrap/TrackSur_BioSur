package com.example.tracksur_biosur.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.tracksur_biosur.data.local.dao.FieldReportDao
import com.example.tracksur_biosur.data.local.entity.FieldReportEntity

@Database(
    entities = [FieldReportEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDataBase : RoomDatabase() {
    abstract fun fieldReportDao(): FieldReportDao

    companion object {
        @Volatile
        private var INSTANCE: AppDataBase? = null

        // Migración 1 -> 2: agrega la columna de equipos sin borrar los reportes existentes
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE field_reports ADD COLUMN equipos TEXT")
            }
        }

        fun getDataBase(context: Context): AppDataBase {
            return INSTANCE ?: synchronized(this){
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDataBase::class.java,
                    "biorsur_database"
                ).addMigrations(MIGRATION_1_2).build()
                INSTANCE = instance
                instance
            }


        }
    }
}
