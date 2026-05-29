package com.wt2dadmuvy.spinbot.view.challenges

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.wt2dadmuvy.spinbot.databinding.FragmentChallengesBinding
import com.wt2dadmuvy.spinbot.model.Challenge
import com.wt2dadmuvy.spinbot.viewmodel.ChallengesViewModel
import com.wt2dadmuvy.spinbot.viewmodel.SharedAudioViewModel

// Fragment de la pantalla de Retos (HU 6).
// Un Fragment es una "sub-pantalla" que vive dentro de una Activity. Tiene su propio ciclo de vida
// (onCreateView, onViewCreated, onDestroyView) y puede aparecer y desaparecer sin reiniciar la app.
// Este Fragment no tiene lógica de negocio: solo observa datos del ViewModel y reacciona a ellos.
class ChallengesFragment : Fragment() {

    // View Binding: forma segura de acceder a las vistas del layout sin usar findViewById.
    // _binding puede ser null (por eso el guión bajo), binding nunca puede ser null en el código normal.
    // Se anula en onDestroyView para no dejar referencias vivas a vistas que ya no existen.
    private var _binding: FragmentChallengesBinding? = null
    private val binding get() = _binding!!

    // viewModels() crea el ViewModel ligado a este Fragment. Si el Fragment se destruye, el ViewModel también.
    private val challengesViewModel: ChallengesViewModel by viewModels()

    // activityViewModels() crea un ViewModel compartido con toda la Activity.
    // Así distintos Fragments pueden comunicarse a través de él (en este caso para el audio).
    private val sharedAudioViewModel: SharedAudioViewModel by activityViewModels()

    private lateinit var challengeAdapter: ChallengeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflar el layout: convertir el XML en vistas reales en memoria.
        _binding = FragmentChallengesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Criterio 1: pedir pausa del audio al entrar a esta pantalla.
        // El HomeFragment observa esta señal y pausa su MediaPlayer.
        sharedAudioViewModel.requestPause(true)
        setupRecyclerView()
        observeViewModel()
        setupListeners()
    }

    override fun onDestroyView() {
        // Limpiar el binding al destruirse la vista para evitar fugas de memoria.
        _binding = null
        super.onDestroyView()
    }

    // Crea el adaptador pasándole los callbacks de editar y eliminar,
    // y lo conecta al RecyclerView con un LinearLayoutManager (lista vertical simple).
    private fun setupRecyclerView() {
        challengeAdapter = ChallengeAdapter(
            onEditClick   = { challenge -> showEditDialog(challenge) },
            onDeleteClick = { challenge -> showDeleteDialog(challenge) }
        )
        binding.rvChallenges.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = challengeAdapter
        }
    }

    // Observa la lista de retos del ViewModel. Cada vez que la base de datos cambia,
    // submitList() le entrega la nueva lista al adaptador y DiffUtil calcula los cambios.
    private fun observeViewModel() {
        challengesViewModel.allChallenges.observe(viewLifecycleOwner) { challenges ->
            challengeAdapter.submitList(challenges)
        }
    }

    private fun setupListeners() {
        binding.btnBackChallenges.setOnClickListener {
            // Criterio 3: al salir, restaurar el audio de fondo antes de navegar.
            sharedAudioViewModel.requestPause(false)
            findNavController().navigateUp()
        }

        // Criterio 8: el FAB naranja abre el diálogo de agregar reto (HU 7).
        binding.fabAddChallenge.setOnClickListener {
            showAddDialog()
        }
    }

    // Lanza el diálogo de agregar reto. childFragmentManager gestiona los Fragments hijos
    // dentro de este Fragment (los diálogos son Fragments también).
    private fun showAddDialog() {
        AddChallengeDialogFragment().show(childFragmentManager, "AddChallengeDialog")
    }

    // Lanza el diálogo de editar, pasándole el reto seleccionado para pre-llenar los campos.
    private fun showEditDialog(challenge: Challenge) {
        EditChallengeDialogFragment.newInstance(challenge)
            .show(childFragmentManager, "EditChallengeDialog")
    }

    // Lanza el diálogo de confirmación de eliminación, pasándole el reto a borrar.
    private fun showDeleteDialog(challenge: Challenge) {
        DeleteChallengeDialogFragment.newInstance(challenge)
            .show(childFragmentManager, "DeleteChallengeDialog")
    }
}
