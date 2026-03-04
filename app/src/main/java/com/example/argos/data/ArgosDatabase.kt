package com.example.argos.data

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

/**
 * Base de données Room pour l'application Argos
 */
@Database(
    entities = [ScriptEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ArgosDatabase : RoomDatabase() {
    
    abstract fun scriptDao(): ScriptDao
    
    companion object {
        @Volatile
        private var INSTANCE: ArgosDatabase? = null
        
        fun getDatabase(context: Context): ArgosDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ArgosDatabase::class.java,
                    "argos_database"
                )
                .fallbackToDestructiveMigration() // Pour le développement, supprime et recrée la DB
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
