package com.wt2dadmuvy.spinbot.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ViewModel del Home. Contiene toda la lógica del juego: estados, countdown y cálculo del giro.
// Al estar aquí y no en el Fragment, la lógica sobrevive a rotaciones de pantalla
// y el Fragment solo se encarga de mostrar lo que el ViewModel le diga.
class HomeViewModel : ViewModel() {

    // El juego tiene exactamente 4 estados posibles. Usar un enum evita usar números o strings
    // sueltos que son fáciles de confundir. El Fragment reacciona diferente según cada estado.
    // INACTIVO     → pantalla inicial, el countdown hace el loop 3-2-1-0 en preview
    // GIRANDO      → la botella está animándose, el botón está oculto
    // CUENTA_REGRESIVA → la botella se detuvo, se muestra el countdown 3-2-1-0 real
    // ESPERANDO_RETO  → el countdown terminó, se debe mostrar el reto (HU 12)
    enum class EstadoJuego { INACTIVO, GIRANDO, CUENTA_REGRESIVA, ESPERANDO_RETO }

    // MutableLiveData es editable solo desde este ViewModel.
    // LiveData es la versión de solo lectura que se expone al Fragment.
    // Así el Fragment puede observar pero nunca cambiar el estado directamente.
    private val _estadoJuego = MutableLiveData(EstadoJuego.INACTIVO)
    val estadoJuego: LiveData<EstadoJuego> = _estadoJuego

    private val _countdown = MutableLiveData(3)
    val countdown: LiveData<Int> = _countdown

    // El delta es cuántos grados va a rotar la botella en este turno.
    // Se calcula en iniciarGiro() y el Fragment lo lee para arrancar la animación.
    private val _deltaGiro = MutableLiveData(0f)
    val deltaGiro: LiveData<Float> = _deltaGiro

    // Guardamos referencia a los Jobs para poder cancelarlos si es necesario.
    // Un Job es la "tarea" que corre dentro de una corrutina.
    private var countdownJob: Job? = null
    private var spinJob: Job? = null

    companion object {
        // Esta constante la usa tanto el ViewModel (para el delay de la corrutina)
        // como el Fragment (para la duración de la animación). Tenerla en un solo lugar
        // garantiza que siempre estén sincronizados.
        const val DURACION_GIRO_MS = 6000L
    }

    // Loop de preview: muestra el countdown 3-2-1-0 en pantalla mientras el juego está inactivo.
    // La condición al inicio evita lanzar una segunda corrutina si ya hay una corriendo.
    fun startCountdownPreview() {
        if (countdownJob?.isActive == true) return

        countdownJob = viewModelScope.launch {
            while (true) {
                for (number in 3 downTo 0) {
                    _countdown.value = number
                    delay(1000)
                }
                // Pequeña pausa antes de reiniciar el loop para que el 0 sea visible un momento.
                delay(700)
                _countdown.value = 3
                delay(700)
            }
        }
    }

    // Se llama cuando el jugador presiona el botón. Orquesta toda la secuencia del turno:
    // 1. Cancela el preview
    // 2. Calcula un ángulo aleatorio de giro
    // 3. Pasa a estado GIRANDO (el Fragment arranca la animación)
    // 4. Espera los 6 segundos del giro
    // 5. Hace el countdown 3-2-1-0
    // 6. Pasa a ESPERANDO_RETO para que se muestre el diálogo de HU 12
    fun iniciarGiro() {
        // Evita lanzar un nuevo giro si ya hay uno en curso.
        if (_estadoJuego.value == EstadoJuego.GIRANDO) return

        countdownJob?.cancel()

        // Entre 3 y 5 vueltas completas (para que el giro se vea largo) más un ángulo
        // de 0 a 359 grados para que la botella pare en una dirección distinta cada vez.
        val vueltasCompletas = (3..5).random() * 360f
        val anguloAleatorio = (0..359).random().toFloat()
        _deltaGiro.value = vueltasCompletas + anguloAleatorio

        _estadoJuego.value = EstadoJuego.GIRANDO

        spinJob = viewModelScope.launch {
            // Esperar exactamente el mismo tiempo que dura la animación en el Fragment.
            delay(DURACION_GIRO_MS)

            _estadoJuego.value = EstadoJuego.CUENTA_REGRESIVA
            for (numero in 3 downTo 0) {
                _countdown.value = numero
                delay(1000)
            }

            _estadoJuego.value = EstadoJuego.ESPERANDO_RETO
        }
    }

    // Vuelve al estado inicial y reactiva el countdown de preview.
    // Lo llama el Fragment cuando HU 12 cierra su diálogo.
    fun reiniciarJuego() {
        spinJob?.cancel()
        _estadoJuego.value = EstadoJuego.INACTIVO
        startCountdownPreview()
    }

    // onCleared() se llama cuando el ViewModel se destruye definitivamente.
    // Cancelamos los Jobs para no dejar corrutinas corriendo en memoria.
    override fun onCleared() {
        countdownJob?.cancel()
        spinJob?.cancel()
        super.onCleared()
    }
}
