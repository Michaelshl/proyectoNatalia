package com.wt2dadmuvy.spinbot.view.challenges

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.wt2dadmuvy.spinbot.databinding.ItemChallengeBinding
import com.wt2dadmuvy.spinbot.model.Challenge

// El Adapter es el puente entre la lista de datos (objetos Challenge) y las vistas del RecyclerView.
// Usa ListAdapter en lugar del Adapter básico porque ListAdapter trae DiffUtil incluido:
// DiffUtil compara la lista antigua con la nueva y solo redibuja los ítems que cambiaron,
// haciendo el RecyclerView más eficiente y con animaciones automáticas al agregar o eliminar.
//
// Los callbacks onEditClick y onDeleteClick se pasan desde el Fragment al crear el Adapter.
// Así el Adapter no necesita saber qué hacer al tocar editar o eliminar, solo avisa al Fragment.
// Esto se llama "separación de responsabilidades": cada parte hace una sola cosa.
class ChallengeAdapter(
    private val onEditClick: (Challenge) -> Unit,
    private val onDeleteClick: (Challenge) -> Unit
) : ListAdapter<Challenge, ChallengeAdapter.ChallengeViewHolder>(DiffCallback) {

    // El ViewHolder representa una fila visible del RecyclerView.
    // RecyclerView reutiliza filas que salen de pantalla para mostrar nuevas (de ahí "Recycler").
    // El ViewHolder guarda referencias a las vistas de esa fila para no tener que buscarlas
    // cada vez que entra en pantalla (eso sería lento con listas largas).
    // Usamos View Binding (ItemChallengeBinding) para acceder a las vistas de forma segura.
    inner class ChallengeViewHolder(
        private val binding: ItemChallengeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        // bind() llena esta fila con los datos del reto que le corresponde.
        // RecyclerView la llama automáticamente cada vez que una fila entra en pantalla.
        fun bind(challenge: Challenge) {
            binding.tvChallengeDescription.text = challenge.description

            // Criterio 9: al tocar editar, se notifica al Fragment para que abra el diálogo de edición (HU 8).
            // La animación de ondas al tocar (ripple naranja) ya está definida en item_challenge.xml.
            binding.btnEditChallenge.setOnClickListener { onEditClick(challenge) }

            // Criterio 10: al tocar eliminar, se notifica al Fragment para que abra el diálogo de confirmación (HU 9).
            binding.btnDeleteChallenge.setOnClickListener { onDeleteClick(challenge) }
        }
    }

    // RecyclerView llama esta función cuando necesita una fila nueva y no hay ninguna reciclada disponible.
    // Aquí se infla el layout XML (item_challenge.xml) y se crea el ViewHolder con él.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChallengeViewHolder {
        val binding = ItemChallengeBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ChallengeViewHolder(binding)
    }

    // RecyclerView llama esta función cada vez que una fila entra en pantalla, sea nueva o reciclada.
    // Obtiene el reto de la posición indicada y le pide al ViewHolder que llene la fila con esos datos.
    override fun onBindViewHolder(holder: ChallengeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    // DiffCallback le dice a ListAdapter cómo comparar el reto viejo con el nuevo.
    // areItemsTheSame: ¿Es el mismo reto? → compara por id (identificador único en la BD).
    // areContentsTheSame: ¿Tiene el mismo contenido? → compara todos los campos del objeto.
    // Si ambas son true, la fila no se redibuja. Si solo la primera es true, solo esa fila se actualiza.
    companion object DiffCallback : DiffUtil.ItemCallback<Challenge>() {
        override fun areItemsTheSame(oldItem: Challenge, newItem: Challenge) =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Challenge, newItem: Challenge) =
            oldItem == newItem
    }
}
