package com.wt2dadmuvy.spinbot.repository

import androidx.lifecycle.LiveData
import com.wt2dadmuvy.spinbot.database.ChallengeDao
import com.wt2dadmuvy.spinbot.model.Challenge

// El Repository es la capa intermedia entre el ViewModel y la base de datos.
// Su propósito es que el ViewModel nunca hable directamente con el DAO.
// Si mañana los retos vinieran de internet en lugar de la BD local, solo cambiaría
// el Repository, y el resto del código no se enteraría.
// Flujo completo: Fragment → ViewModel → Repository → DAO → SQLite
class ChallengeRepository(private val challengeDao: ChallengeDao) {

    // LiveData con la lista de todos los retos. La obtiene del DAO una sola vez al crear el Repository.
    // Desde ese momento, Room actualiza el LiveData automáticamente cada vez que la tabla cambia,
    // y la pantalla reacciona sin que tengamos que hacer nada más.
    val allChallenges: LiveData<List<Challenge>> = challengeDao.getAllChallenges()

    // Guarda un reto nuevo en la base de datos.
    // Es "suspend" porque el DAO también es suspend: la operación corre en segundo plano
    // y el ViewModel espera a que termine sin bloquear la pantalla.
    suspend fun insert(challenge: Challenge) {
        challengeDao.insertChallenge(challenge)
    }

    // Modifica un reto que ya existe. Room lo identifica por su campo "id".
    suspend fun update(challenge: Challenge) {
        challengeDao.updateChallenge(challenge)
    }

    // Borra un reto de la base de datos. Room también lo identifica por "id".
    suspend fun delete(challenge: Challenge) {
        challengeDao.deleteChallenge(challenge)
    }
}
