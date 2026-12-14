package com.cartercoach.tv.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "perfil")
data class PerfilEntity(
    @PrimaryKey val id: Int = 1,
    val alturaCm: Int,
    val pesoKg: Double,
    val idade: Int,
    val lesoes: String,
    /** Nomes de [com.cartercoach.tv.domain.Equipamento] separados por vírgula. */
    val equipamentos: String,
    val diasPorSemana: Int,
    val minutosPorSessao: Int,
    val avisoAceitoEm: Long,
)

@Entity(tableName = "nivel")
data class NivelEntity(
    @PrimaryKey val trilha: String,
    val nivel: Int,
    val atualizadoEm: Long,
)

@Entity(tableName = "avaliacao")
data class AvaliacaoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val criadaEm: Long,
    /** [com.cartercoach.tv.domain.RespostaCoach] já com níveis limitados, em JSON. */
    val respostaJson: String,
    val alertasJson: String,
    val planoDaIa: Boolean,
    val modoDemo: Boolean,
)

@Entity(tableName = "plano")
data class PlanoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val criadoEm: Long,
    val planoJson: String,
    /** Níveis para os quais o plano foi montado ([com.cartercoach.tv.domain.NiveisTrilha] em JSON). */
    val niveisJson: String,
    val origem: String,
    val avaliacaoId: Long?,
    val ativo: Boolean,
)

@Entity(tableName = "treino")
data class TreinoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val data: Long,
    val planoId: Long,
    /** Índice da sessão no plano achatado (semana 1 sessão 1 = 0). */
    val indiceSessao: Int,
    val nomeSessao: String,
    val rpe: Int,
    val duracaoSeg: Int,
)

@Entity(tableName = "registro_trilha")
data class RegistroTrilhaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treinoId: Long,
    val data: Long,
    val trilha: String,
    val nivel: Int,
    val seriesAlvo: Int,
    val seriesConcluidas: Int,
    val rpe: Int,
    val maisFacil: Int,
)

@Entity(tableName = "medida")
data class MedidaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val data: Long,
    val pesoKg: Double?,
    val maxFlexoesInclinadas: Int?,
    val pranchaSegundos: Int?,
    val agachamentos: Int?,
)

@Dao
interface CoachDao {
    @Query("SELECT * FROM perfil WHERE id = 1")
    fun perfil(): Flow<PerfilEntity?>

    @Query("SELECT * FROM perfil WHERE id = 1")
    suspend fun perfilAgora(): PerfilEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvarPerfil(p: PerfilEntity)

    @Query("SELECT * FROM nivel")
    fun niveis(): Flow<List<NivelEntity>>

    @Query("SELECT * FROM nivel")
    suspend fun niveisAgora(): List<NivelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvarNiveis(n: List<NivelEntity>)

    @Insert
    suspend fun inserirAvaliacao(a: AvaliacaoEntity): Long

    @Query("SELECT * FROM avaliacao ORDER BY criadaEm DESC LIMIT 1")
    fun ultimaAvaliacao(): Flow<AvaliacaoEntity?>

    @Query("SELECT * FROM avaliacao WHERE id = :id")
    suspend fun avaliacao(id: Long): AvaliacaoEntity?

    @Query("UPDATE plano SET ativo = 0")
    suspend fun desativarPlanos()

    @Insert
    suspend fun inserirPlano(p: PlanoEntity): Long

    @Query("SELECT * FROM plano WHERE ativo = 1 ORDER BY criadoEm DESC LIMIT 1")
    fun planoAtivo(): Flow<PlanoEntity?>

    @Query("SELECT * FROM plano WHERE ativo = 1 ORDER BY criadoEm DESC LIMIT 1")
    suspend fun planoAtivoAgora(): PlanoEntity?

    @Insert
    suspend fun inserirTreino(t: TreinoEntity): Long

    @Query("SELECT COUNT(*) FROM treino WHERE planoId = :planoId")
    fun treinosDoPlano(planoId: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM treino WHERE planoId = :planoId")
    suspend fun treinosDoPlanoAgora(planoId: Long): Int

    @Query("SELECT * FROM treino ORDER BY data DESC LIMIT :n")
    suspend fun ultimosTreinos(n: Int): List<TreinoEntity>

    @Insert
    suspend fun inserirRegistros(r: List<RegistroTrilhaEntity>)

    @Query("SELECT * FROM registro_trilha WHERE trilha = :trilha ORDER BY data ASC, id ASC")
    suspend fun registrosDaTrilha(trilha: String): List<RegistroTrilhaEntity>

    @Insert
    suspend fun inserirMedida(m: MedidaEntity): Long

    @Query("SELECT * FROM medida ORDER BY data ASC")
    fun medidas(): Flow<List<MedidaEntity>>
}

@Database(
    entities = [
        PerfilEntity::class, NivelEntity::class, AvaliacaoEntity::class, PlanoEntity::class,
        TreinoEntity::class, RegistroTrilhaEntity::class, MedidaEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class BancoCoach : RoomDatabase() {
    abstract fun dao(): CoachDao

    companion object {
        fun criar(context: Context): BancoCoach =
            Room.databaseBuilder(context, BancoCoach::class.java, "carter_coach.db").build()
    }
}
