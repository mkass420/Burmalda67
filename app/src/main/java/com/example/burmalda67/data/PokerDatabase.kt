package com.example.burmalda67.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.withTransaction

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey val code: String,
    val name: String,
    val blinds: String,
    val seatsTotal: Int,
)

@Entity(
    tableName = "users",
    foreignKeys = [ForeignKey(RoomEntity::class, ["code"], ["currentRoomId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("currentRoomId")],
)
data class UserEntity(
    @PrimaryKey val id: Int,
    val nickname: String,
    val chips: Int,
    val currentRoomId: String?,
)

@Entity(
    tableName = "room_player_stats",
    primaryKeys = ["userId", "roomId"],
    foreignKeys = [
        ForeignKey(UserEntity::class, ["id"], ["userId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(RoomEntity::class, ["code"], ["roomId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("roomId")],
)
data class RoomPlayerStats(
    val userId: Int,
    val roomId: String,
    val handsPlayed: Int,
    val handsWon: Int,
    val netChips: Int,
)

data class RoomWithPlayers(
    @Embedded val room: RoomEntity,
    @Relation(parentColumn = "code", entityColumn = "currentRoomId") val players: List<UserEntity>,
) {
    fun toTable() = PokerTable(room.code, room.name, room.blinds, players.size, room.seatsTotal)
}

data class StatsRow(val label: String, val handsPlayed: Int, val handsWon: Int, val netChips: Int)

@Dao
interface PokerDao {
    @Transaction
    @Query("SELECT * FROM rooms ORDER BY rowid")
    suspend fun rooms(): List<RoomWithPlayers>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun user(id: Int): UserEntity?

    @Query("""
        SELECT users.nickname AS label, stats.handsPlayed, stats.handsWon, stats.netChips
        FROM room_player_stats AS stats JOIN users ON users.id = stats.userId
        WHERE stats.roomId = :code ORDER BY users.nickname
    """)
    suspend fun roomStats(code: String): List<StatsRow>

    @Query("""
        SELECT rooms.name AS label, stats.handsPlayed, stats.handsWon, stats.netChips
        FROM room_player_stats AS stats JOIN rooms ON rooms.code = stats.roomId
        WHERE stats.userId = :id ORDER BY rooms.name
    """)
    suspend fun playerStats(id: Int): List<StatsRow>

    @Insert suspend fun insertRooms(rooms: List<RoomEntity>)
    @Insert suspend fun insertUsers(users: List<UserEntity>)
    @Insert suspend fun insertStats(stats: List<RoomPlayerStats>)

    @Query("UPDATE users SET nickname = :nickname WHERE id = :id AND nickname = 'Burmalda'")
    suspend fun renameDemoUser(id: Int, nickname: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addDemoUsers(users: List<UserEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addDemoStats(stats: List<RoomPlayerStats>)
}

@Database(entities = [RoomEntity::class, UserEntity::class, RoomPlayerStats::class], version = 1, exportSchema = false)
abstract class PokerDatabase : RoomDatabase() {
    abstract fun pokerDao(): PokerDao

    suspend fun seed() = withTransaction {
        val dao = pokerDao()
        if (dao.user(CURRENT_USER) == null) seedInitialData(dao)

        dao.renameDemoUser(CURRENT_USER, MockData.player.nickname)
        dao.addDemoUsers(listOf(
            UserEntity(101, "Генерал Майонез", 18000, null),
            UserEntity(102, "Пончик", 15000, null),
        ))
        dao.addDemoStats(listOf(
            RoomPlayerStats(101, "ACE777", 32, 11, 900),
            RoomPlayerStats(101, "42BRO", 21, 5, -250),
            RoomPlayerStats(102, "ACE777", 16, 4, -400),
            RoomPlayerStats(102, "42BRO", 28, 12, 1050),
        ))
    }

    private suspend fun seedInitialData(dao: PokerDao) {
        dao.insertRooms(MockData.tables.map { RoomEntity(it.code, it.name, it.blinds, it.seatsTotal) })
        val player = MockData.player
        val users = mutableListOf(UserEntity(CURRENT_USER, player.nickname, player.chips, "ACE777"))
        MockData.tables.forEach { table ->
            val occupiedByCurrentUser = users.count { it.currentRoomId == table.code }
            repeat(table.seatsTaken - occupiedByCurrentUser) {
                val id = users.size + 1
                users.add(UserEntity(id, "Игрок $id", 10000, table.code))
            }
        }
        val formerPlayerId = users.size + 1
        users.add(UserEntity(formerPlayerId, "Полковник Воздухан", 12000, null))
        dao.insertUsers(users)
        dao.insertStats(listOf(
            RoomPlayerStats(CURRENT_USER, "ACE777", 24, 8, 850),
            RoomPlayerStats(CURRENT_USER, "42BRO", 12, 3, -300),
            RoomPlayerStats(2, "ACE777", 38, 9, -500),
            RoomPlayerStats(formerPlayerId, "ACE777", 18, 7, 1200),
        ))
    }

    companion object {
        const val CURRENT_USER = 1
        private var instance: PokerDatabase? = null

        @Synchronized
        fun get(context: Context): PokerDatabase =
            instance ?: Room.databaseBuilder(context.applicationContext, PokerDatabase::class.java, "poker.db")
                .build().also { instance = it }
    }
}
