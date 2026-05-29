package com.wt2dadmuvy.spinbot.view.home

import android.animation.ObjectAnimator
import android.content.Intent
import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.wt2dadmuvy.spinbot.R
import com.wt2dadmuvy.spinbot.databinding.FragmentHomeBinding
import com.wt2dadmuvy.spinbot.viewmodel.HomeViewModel
import com.wt2dadmuvy.spinbot.viewmodel.SharedAudioViewModel

// Fragment principal del juego (Home).
// Siguiendo MVVM, este Fragment no tiene lógica del juego: solo observa el ViewModel
// y actualiza la UI según el estado que recibe. Toda la lógica vive en HomeViewModel.
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    // viewModels(): ViewModel ligado a este Fragment.
    private val homeViewModel: HomeViewModel by viewModels()

    // activityViewModels(): ViewModel compartido con la Activity completa.
    // Permite que ChallengesFragment e InstructionsFragment le pidan a este Fragment
    // que pause la música sin conocerlo directamente.
    private val sharedAudioViewModel: SharedAudioViewModel by activityViewModels()

    // Dos MediaPlayers separados: uno para la música de fondo y otro para el sonido de giro.
    // Se manejan por separado porque tienen ciclos de vida distintos.
    private var backgroundMusic: MediaPlayer? = null
    private var spinSound: MediaPlayer? = null

    // Estado local del botón de audio. Se sincroniza con SharedAudioViewModel en observeSharedAudio().
    private var isAudioOn = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbarListeners()
        configureAnimations()
        observeViewModel()
        // Inicia el countdown 3-2-1-0 de preview para que la pantalla se vea animada desde el principio.
        homeViewModel.startCountdownPreview()
        observeSharedAudio()
        setupSpinButton()
    }

    // onResume se llama cada vez que este Fragment vuelve a ser visible
    // (al volver de instrucciones, de retos, o al desbloquear el teléfono).
    override fun onResume() {
        super.onResume()
        if (isAudioOn) startBackgroundMusic()
        // Pre-cargar el sonido de giro aquí para que esté listo instantáneamente al presionar el botón.
        // Si se creara al momento del click habría un pequeño retraso perceptible.
        initSpinSound()
    }

    // onPause se llama al salir a otra pantalla o al minimizar la app.
    override fun onPause() {
        stopSpinSound()
        pauseBackgroundMusic()
        super.onPause()
    }

    // onDestroyView se llama cuando la vista del Fragment se destruye (pero no necesariamente el Fragment).
    // Aquí se liberan los MediaPlayers y se anula el binding para evitar fugas de memoria.
    override fun onDestroyView() {
        releaseSpinSound()
        releaseBackgroundMusic()
        _binding = null
        super.onDestroyView()
    }

    // Las ondas de pulso alrededor del botón son dos vistas animadas con un desfase de 1 segundo
    // para crear el efecto de ondas concéntricas. Se recrea en onJuegoInactivo() para reactivarlas
    // después de cada partida.
    private fun configureAnimations() {
        val pulseAnimation1 = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse_ripple)
        val pulseAnimation2 = AnimationUtils.loadAnimation(requireContext(), R.anim.pulse_ripple)
        pulseAnimation2.startOffset = 1000
        binding.viewPulse1.startAnimation(pulseAnimation1)
        binding.viewPulse2.startAnimation(pulseAnimation2)
    }

    // Observa los LiveData del ViewModel. Cada vez que el ViewModel cambia un valor,
    // Android llama automáticamente al bloque correspondiente y actualiza la UI.
    private fun observeViewModel() {
        // Actualiza el número del countdown en pantalla cada vez que cambia.
        homeViewModel.countdown.observe(viewLifecycleOwner) { number ->
            binding.tvCountdown.text = number.toString()
        }

        // Reacciona al cambio de estado del juego llamando la función correspondiente.
        homeViewModel.estadoJuego.observe(viewLifecycleOwner) { estado ->
            when (estado) {
                HomeViewModel.EstadoJuego.GIRANDO          -> onBottellaGirando()
                HomeViewModel.EstadoJuego.CUENTA_REGRESIVA -> onCuentaRegresiva()
                HomeViewModel.EstadoJuego.ESPERANDO_RETO   -> onEsperandoReto()
                HomeViewModel.EstadoJuego.INACTIVO         -> onJuegoInactivo()
            }
        }
    }

    // El audio se controla directamente en el click listener (no en el observer de LiveData)
    // porque los observers tienen un pequeño retraso al procesarse. Poner el audio aquí garantiza
    // que el sonido arranque en el mismo instante en que el usuario toca el botón.
    private fun setupSpinButton() {
        binding.btnPressMe.setOnClickListener {
            if (isAudioOn) {
                pauseBackgroundMusic()
                playSpinSound()
            }
            homeViewModel.iniciarGiro()
        }
    }

    // Estado GIRANDO: ocultar el botón para que no se pueda presionar durante el giro,
    // y arrancar la animación de la botella con el delta calculado por el ViewModel.
    private fun onBottellaGirando() {
        binding.btnPressMe.clearAnimation()
        binding.btnPressMe.visibility = View.INVISIBLE
        animarBotella(homeViewModel.deltaGiro.value ?: 0f)
    }

    // Estado CUENTA_REGRESIVA: la botella ya se detuvo, se para el sonido de giro.
    // El countdown 3-2-1-0 lo maneja el ViewModel y el observer de arriba lo muestra.
    private fun onCuentaRegresiva() {
        stopSpinSound()
    }

    // Estado ESPERANDO_RETO: el countdown llegó a 0.
    // TODO HU 12: reemplazar por ShowRandomChallengeDialog().show(childFragmentManager, "RandomChallengeDialog")
    // El diálogo debe llamar homeViewModel.reiniciarJuego() al cerrar
    private fun onEsperandoReto() {
        Toast.makeText(requireContext(), "Pendiente HU 12", Toast.LENGTH_SHORT).show()
        homeViewModel.reiniciarJuego()
    }

    // Estado INACTIVO: mostrar el botón de nuevo, reactivar las ondas y reanudar la música.
    private fun onJuegoInactivo() {
        binding.btnPressMe.visibility = View.VISIBLE
        configureAnimations()
        if (isAudioOn && backgroundMusic != null) startBackgroundMusic()
    }

    // Anima la botella usando ObjectAnimator, que interpola el valor de la propiedad "rotation"
    // desde la posición actual hasta la posición actual + delta.
    // Leer binding.imgBottle.rotation como punto de partida es lo que garantiza que la botella
    // siempre arranque desde donde quedó en el turno anterior (Criterio 4).
    // DecelerateInterpolator(2f) hace que la rotación sea rápida al inicio y lenta al final,
    // simulando el frenado natural de una botella real.
    private fun animarBotella(delta: Float) {
        val rotacionActual = binding.imgBottle.rotation
        ObjectAnimator.ofFloat(binding.imgBottle, "rotation", rotacionActual, rotacionActual + delta).apply {
            duration = HomeViewModel.DURACION_GIRO_MS
            interpolator = DecelerateInterpolator(2f)
            start()
        }
    }

    // ── Música de fondo ──────────────────────────────────────────────────────

    // Crea el MediaPlayer de la música la primera vez (si no existe) y lo inicia.
    // isLooping = true hace que la música se repita indefinidamente.
    private fun startBackgroundMusic() {
        if (backgroundMusic == null) {
            backgroundMusic = MediaPlayer.create(requireContext(), R.raw.game_background).apply {
                isLooping = true
                setVolume(0.45f, 0.45f)
            }
        }
        backgroundMusic?.let { if (!it.isPlaying) it.start() }
    }

    private fun pauseBackgroundMusic() {
        backgroundMusic?.let { if (it.isPlaying) it.pause() }
    }

    // release() libera los recursos del sistema operativo que usa el MediaPlayer.
    // Es importante llamarlo cuando la vista se destruye para no desperdiciar memoria.
    private fun releaseBackgroundMusic() {
        backgroundMusic?.release()
        backgroundMusic = null
    }

    // ── Sonido de giro (HU 11) ───────────────────────────────────────────────

    // Pre-carga el MediaPlayer del sonido de giro en onResume para que esté listo al instante.
    // Solo lo crea si no existe (evita crear múltiples instancias si onResume se llama varias veces).
    private fun initSpinSound() {
        if (spinSound == null) {
            spinSound = MediaPlayer.create(requireContext(), R.raw.spin_sound)?.apply {
                // isLooping = false: el sonido se reproduce una sola vez.
                // Con true el sonido se reiniciaba al terminar, creando un corte audible durante los 6 segundos.
                isLooping = false
                setVolume(0.8f, 0.8f)
            }
        }
    }

    // seekTo(0) devuelve el sonido al inicio antes de reproducirlo.
    // Esto garantiza que siempre empiece desde el principio aunque ya se haya reproducido antes.
    private fun playSpinSound() {
        spinSound?.apply { seekTo(0); start() }
    }

    // Pausa el sonido y lo devuelve al inicio para dejarlo listo para la próxima partida.
    private fun stopSpinSound() {
        spinSound?.apply { if (isPlaying) { pause(); seekTo(0) } }
    }

    private fun releaseSpinSound() {
        spinSound?.release()
        spinSound = null
    }

    // ── Audio compartido entre pantallas ────────────────────────────────────

    // Observa dos señales del SharedAudioViewModel:
    // isAudioOn: el usuario tocó el botón de silencio → actualizar ícono y estado local.
    // pauseRequested: otra pantalla (Retos, Instrucciones) entró o salió → pausar o reanudar música.
    private fun observeSharedAudio() {
        sharedAudioViewModel.isAudioOn.observe(viewLifecycleOwner) { isOn ->
            isAudioOn = isOn
            updateAudioIconUI(isOn)
        }

        sharedAudioViewModel.pauseRequested.observe(viewLifecycleOwner) { shouldPause ->
            if (shouldPause) pauseBackgroundMusic()
            else if (isAudioOn && backgroundMusic != null) startBackgroundMusic()
        }
    }

    // Cambia el ícono del botón de audio según el estado actual.
    private fun updateAudioIconUI(isOn: Boolean) {
        binding.customToolbar.btnAudio.setImageResource(
            if (isOn) R.drawable.volume_up else R.drawable.volume_off
        )
        binding.customToolbar.btnAudio.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(requireContext(), R.color.orange)
        )
    }

    // ── Toolbar ──────────────────────────────────────────────────────────────

    private fun setupToolbarListeners() {
        // Abre la Play Store en el navegador (botón de calificar).
        binding.customToolbar.btnCalificar.setOnClickListener {
            val url = "https://play.google.com/store/apps/details?id=com.nequi.MobileApp&hl=es_419&gl=es"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }

        // Enciende o apaga el audio. Si se apaga, también para el sonido de giro por si estaba sonando.
        binding.customToolbar.btnAudio.setOnClickListener {
            val newState = !isAudioOn
            sharedAudioViewModel.setAudioOn(newState)
            if (newState) {
                Toast.makeText(requireContext(), "Audio: Encendido", Toast.LENGTH_SHORT).show()
                startBackgroundMusic()
            } else {
                Toast.makeText(requireContext(), "Audio: Pausado", Toast.LENGTH_SHORT).show()
                pauseBackgroundMusic()
                stopSpinSound()
            }
        }

        // Navigation Component: navega a la pantalla de instrucciones usando la acción del nav_graph.
        binding.customToolbar.btnInstrucciones.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_instructionsFragment)
        }

        // Navigation Component: navega a la pantalla de retos.
        binding.customToolbar.btnRetos.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_challengesFragment)
        }

        // Abre el menú para compartir la app con texto predefinido.
        binding.customToolbar.btnCompartir.setOnClickListener {
            val texto = "App pico botella\nSolo los valientes lo juegan !!\nhttps://play.google.com/store/apps/details?id=com.nequi.MobileApp&hl=es_419&gl=es"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, texto)
            }
            startActivity(Intent.createChooser(shareIntent, "Compartir aplicación vía:"))
        }
    }
}
