package com.aryasaputra.macrostarter

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment

class ProfileFragment : Fragment() {

    private lateinit var macroRepository: MacroRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        macroRepository = MacroRepository(requireContext())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<Button>(R.id.openRuleSettingsButton).setOnClickListener {
            val macroId = macroRepository.getActiveMacroId()
                ?: macroRepository.listMacros().firstOrNull()?.id
            startActivity(Intent(requireContext(), RuleSettingsActivity::class.java).apply {
                putExtra(RuleSettingsActivity.EXTRA_MACRO_ID, macroId)
            })
        }
    }
}
