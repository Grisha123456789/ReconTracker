package com.hryhorii.reconapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.hryhorii.reconapp.data.dao.CarDao
import com.hryhorii.reconapp.data.dao.PhotoDao
import com.hryhorii.reconapp.data.dao.StageDao
import com.hryhorii.reconapp.data.dao.WashItemDao
import com.hryhorii.reconapp.data.dao.WorkerDao
import com.hryhorii.reconapp.data.entity.Car
import com.hryhorii.reconapp.data.entity.Photo
import com.hryhorii.reconapp.data.entity.Stage
import com.hryhorii.reconapp.data.entity.StatusHistory
import com.hryhorii.reconapp.data.entity.WashItem
import com.hryhorii.reconapp.data.entity.Worker
import net.sqlcipher.database.SupportFactory
import java.security.SecureRandom

@Database(
    entities = [Car::class, Worker::class, Stage::class, WashItem::class, Photo::class, StatusHistory::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun carDao(): CarDao
    abstract fun workerDao(): WorkerDao
    abstract fun stageDao(): StageDao
    abstract fun washItemDao(): WashItemDao
    abstract fun photoDao(): PhotoDao

    companion object {
        private const val DB_NAME = "recon_tracker.db"
        private const val PREFS_NAME = "recon_tracker_secure_prefs"
        private const val KEY_ALIAS = "db_passphrase"

        @Volatile private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }

        private fun build(context: Context): AppDatabase {
            val passphrase = getOrCreatePassphrase(context)
            val factory = SupportFactory(passphrase)
            return Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration() // MVP only — replace with real migrations before real data piles up
                .build()
        }

        /**
         * The SQLCipher passphrase never touches source code or the database file itself.
         * It's a random 256-bit key, generated once and stored in EncryptedSharedPreferences,
         * which in turn is protected by a key that lives in the Android Keystore (hardware-backed
         * on most devices). Losing the phone without a backup means losing the key too — see
         * README for the backup story before this goes into daily use.
         */
        private fun getOrCreatePassphrase(context: Context): ByteArray {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            val prefs = EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            val existing = prefs.getString(KEY_ALIAS, null)
            if (existing != null) {
                return existing.split(",").map { it.toByte() }.toByteArray()
            }

            val newKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
            prefs.edit().putString(KEY_ALIAS, newKey.joinToString(",")).apply()
            return newKey
        }
    }
}
