package com.wt2dadmuvy.spinbot.database

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.wt2dadmuvy.spinbot.model.Challenge

// DAO = Data Access Object. Es la interfaz que le dice a Room qué operaciones se pueden hacer
// sobre la tabla "Challenge" en la base de datos. Room genera el código SQL real al compilar,
// nosotros solo declaramos qué queremos hacer con anotaciones como @Insert, @Query, etc.
// Es una interfaz (no una clase) porque Room la implementa automáticamente.
@Dao
interface ChallengeDao {

    // Trae todos los retos guardados, ordenados del más nuevo al más viejo (id más alto = más reciente).
    // Retorna LiveData: cuando la tabla cambie, la pantalla se actualiza sola sin llamar esta función de nuevo.
    // Room se encarga de avisar el cambio automáticamente.
    // ORDER BY id DESC cumple el Criterio 6 de HU6: el reto nuevo siempre aparece arriba.
    @Query("SELECT * FROM Challenge ORDER BY id DESC")
    fun getAllChallenges(): LiveData<List<Challenge>>

    // Inserta un reto nuevo en la tabla.
    // "suspend" significa que esta función corre en segundo plano y no congela la pantalla mientras trabaja.
    // Room maneja ese hilo de fondo automáticamente cuando la función es suspend.
    @Insert
    suspend fun insertChallenge(challenge: Challenge)

    // Actualiza un reto que ya existe. Room sabe cuál fila modificar usando el campo "id" del objeto.
    @Update
    suspend fun updateChallenge(challenge: Challenge)

    // Elimina un reto. Room también usa el "id" para identificar cuál fila borrar.
    @Delete
    suspend fun deleteChallenge(challenge: Challenge)
}
