package com.wt2dadmuvy.spinbot.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.wt2dadmuvy.spinbot.database.AppDatabase
import com.wt2dadmuvy.spinbot.model.Challenge
import com.wt2dadmuvy.spinbot.repository.ChallengeRepository
import kotlinx.coroutines.launch

// El ViewModel es el intermediario entre la pantalla (Fragment) y los datos (Repository).
// Usa AndroidViewModel en lugar de ViewModel porque necesita el "Application context"
// para poder inicializar la base de datos Room. Nunca se guarda un Fragment o Activity aquí
// porque el ViewModel vive más tiempo que ellos y causaría fuga de memoria.
// Si el usuario rota la pantalla, el Fragment se destruye y recrea, pero el ViewModel
// sobrevive y conserva los datos sin volver a consultar la base de datos.
class ChallengesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChallengeRepository

    // Esta es la lista de retos que observa el Fragment. Al ser LiveData, cada vez que
    // se agrega, edita o elimina un reto en la BD, el Fragment recibe la lista actualizada
    // automáticamente y refresca el RecyclerView.
    val allChallenges: LiveData<List<Challenge>>

    // init se ejecuta una sola vez cuando el ViewModel se crea.
    // Aquí se arma la cadena: AppDatabase → DAO → Repository → LiveData.
    init {
        val dao = AppDatabase.getDatabase(application).challengeDao()
        repository = ChallengeRepository(dao)
        allChallenges = repository.allChallenges
    }

    // Lanza una corrutina en viewModelScope para guardar el reto en segundo plano.
    // viewModelScope cancela la corrutina automáticamente si el ViewModel se destruye,
    // así nunca queda una operación suelta corriendo después de que el usuario salió.
    fun insert(challenge: Challenge) {
        viewModelScope.launch { repository.insert(challenge) }
    }

    // Mismo patrón que insert: corrutina en segundo plano para modificar el reto.
    fun update(challenge: Challenge) {
        viewModelScope.launch { repository.update(challenge) }
    }

    // Mismo patrón: corrutina para eliminar el reto sin bloquear la pantalla.
    fun delete(challenge: Challenge) {
        viewModelScope.launch { repository.delete(challenge) }
    }
}
