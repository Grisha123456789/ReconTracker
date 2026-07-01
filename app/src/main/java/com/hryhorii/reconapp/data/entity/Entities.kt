package com.hryhorii.reconapp.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Roles matter for two things: which tab the work entry shows up under on the car
 * detail screen, and which worker list to offer when picking "who did it".
 */
enum class WorkerRole {
    MECHANIC,       // Механик
    ELECTRICIAN,    // Электрик
    BODYWORK,       // Бляхарь / рихтовщик / лакерник (kuzow/lakiernik)
    OTHER           // Другое
}

/**
 * Life-cycle status of a car. Deliberately NOT tied to calendar months —
 * search/filter/report always work off these statuses and off actual event
 * dates on Car/Stage, never off "which month the row was created in".
 */
enum class CarStatus {
    INTAKE,          // Принята
    IN_REPAIR,       // В ремонте / едет по постам
    WASHING,         // На мойке
    PHOTOGRAPHY,     // Фотосъёмка для объявления
    ON_LOT,          // На площадке (плац), ждёт покупателя
    SOLD             // Продана
}

@Entity(tableName = "cars")
data class Car(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    val plateNumber: String,          // номер, распознанный/введённый
    val vin: String? = null,          // VIN, распознанный/введённый

    val make: String? = null,         // марка (авто-подтянута по VIN, либо вручную)
    val model: String? = null,        // модель
    val year: Int? = null,

    val status: CarStatus = CarStatus.INTAKE,

    val intakeDate: Long,             // дата приёмки (epoch millis)
    val washDate: Long? = null,       // дата выезда на мойку
    val washTotal: Double? = null,    // зарезервировано: общая сумма за мойку (можно уточнить позже)
    val lotDate: Long? = null,        // дата выезда на плац
    val soldDate: Long? = null,

    val purchasePrice: Double? = null,
    val salePrice: Double? = null,

    val notes: String? = null,

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workers")
data class Worker(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: WorkerRole,
    val active: Boolean = true
)

/**
 * One unit of work done on a car by one worker/role. A car can have many
 * Stage rows across different roles and different dates — this is what lets
 * the report reconstruct "who did what and what it cost" regardless of when
 * the car eventually reaches the lot.
 */
@Entity(
    tableName = "stages",
    foreignKeys = [
        ForeignKey(entity = Car::class, parentColumns = ["id"], childColumns = ["carId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Worker::class, parentColumns = ["id"], childColumns = ["workerId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("carId"), Index("workerId")]
)
data class Stage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val workerId: Long?,           // null if worker was deleted or "other, unnamed"
    val role: WorkerRole,          // denormalized so filtering survives worker deletion

    val descriptionOriginal: String, // текст как ввёл пользователь (RU/UK)
    val descriptionPl: String,       // польский перевод, проверенный/подправленный перед сохранением

    val cost: Double? = null,
    val date: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * A single line item in the car-wash checklist (Керхер, Полировка, химчистка...).
 * Deliberately free-form (name + price) rather than a fixed enum, since the
 * user said the exact wash price list still needs to be worked out — this
 * shape lets that list evolve without a schema change.
 */
@Entity(
    tableName = "wash_items",
    foreignKeys = [ForeignKey(entity = Car::class, parentColumns = ["id"], childColumns = ["carId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("carId")]
)
data class WashItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val name: String,           // напр. "Керхер", "Полировка", "Химчистка сидений"
    val price: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class PhotoType {
    PLATE, VIN, EXTERIOR, INTERIOR, STAGE, LISTING
}

@Entity(
    tableName = "photos",
    foreignKeys = [
        ForeignKey(entity = Car::class, parentColumns = ["id"], childColumns = ["carId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Stage::class, parentColumns = ["id"], childColumns = ["stageId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("carId"), Index("stageId")]
)
data class Photo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val stageId: Long? = null,
    val type: PhotoType,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Full audit trail of status changes — the basis for "where is this car stuck". */
@Entity(
    tableName = "status_history",
    foreignKeys = [ForeignKey(entity = Car::class, parentColumns = ["id"], childColumns = ["carId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("carId")]
)
data class StatusHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val oldStatus: CarStatus?,
    val newStatus: CarStatus,
    val changedAt: Long = System.currentTimeMillis()
)
