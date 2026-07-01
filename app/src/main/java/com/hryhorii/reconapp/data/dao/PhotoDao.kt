package com.hryhorii.reconapp.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.hryhorii.reconapp.data.entity.Photo
import com.hryhorii.reconapp.data.entity.PhotoType
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {

    @Insert
    suspend fun insert(photo: Photo): Long

    @Query("SELECT * FROM photos WHERE carId = :carId ORDER BY createdAt ASC")
    fun observeForCar(carId: Long): Flow<List<Photo>>

    @Query("SELECT * FROM photos WHERE carId = :carId AND type = :type ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestOfType(carId: Long, type: PhotoType): Photo?
}
