package com.example.liushimin2024110523.exp04

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.view.View
import androidx.fragment.app.Fragment
import com.example.liushimin2024110523.exp04.databinding.ActivityMainBinding

class ProfileFragment : Fragment(R.layout.activity_main) {
    private var viewBinding: ActivityMainBinding? = null
    private val binding get() = checkNotNull(viewBinding)
    private lateinit var store: ExperimentStore
    private var playerName = ""
    private var playerGender = ""
    private var playerStudentId = ""
    private var playerPhone = ""
    private var playerEmail = ""
    private var playerHobby = ""
    private var highScore = 0

    private val editInfoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            playerName = data.getStringExtra(getString(R.string.extra_name)) ?: playerName
            playerGender = data.getStringExtra(getString(R.string.extra_gender)) ?: playerGender
            playerStudentId = data.getStringExtra(getString(R.string.extra_student_id)) ?: playerStudentId
            playerPhone = data.getStringExtra(getString(R.string.extra_phone)) ?: playerPhone
            playerEmail = data.getStringExtra(getString(R.string.extra_email)) ?: playerEmail
            playerHobby = data.getStringExtra(getString(R.string.extra_hobby)) ?: playerHobby
            val saved = store.write("profile.bin", PlayerProfile(
                playerName, playerGender, playerStudentId, playerPhone, playerEmail, playerHobby
            ))
            if (!saved) loadProfile()
            if (viewBinding != null) refreshPlayerInfo()
            Toast.makeText(requireContext(), if (saved) R.string.info_saved else R.string.save_failed, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewBinding = ActivityMainBinding.bind(view)
        store = ExperimentStore(requireContext())
        binding.homeToolbar.inflateMenu(R.menu.main_menu)
        binding.homeToolbar.setOnMenuItemClickListener { item ->
            if (item.itemId != R.id.action_about) return@setOnMenuItemClickListener false
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.got_it, null).show()
            true
        }
        loadProfile()
        highScore = (2..3).maxOf { store.read<GameHistory>("game-$it.bin")?.bestScore ?: 0 }
        refreshPlayerInfo()

        binding.btnEditInfo.pressFeedback()
        binding.btnPlayGame.pressFeedback()
        binding.btnEditInfo.setOnClickListener {
            val editIntent = Intent(requireContext(), EditInfoActivity::class.java).apply {
                putExtra(getString(R.string.extra_name), playerName)
                putExtra(getString(R.string.extra_gender), playerGender)
                putExtra(getString(R.string.extra_student_id), playerStudentId)
                putExtra(getString(R.string.extra_phone), playerPhone)
                putExtra(getString(R.string.extra_email), playerEmail)
                putExtra(getString(R.string.extra_hobby), playerHobby)
            }
            editInfoLauncher.launch(editIntent)
        }
        binding.btnPlayGame.setOnClickListener {
            (requireActivity() as MainActivity).selectPage(1)
        }
    }

    private fun loadProfile() {
        val saved = store.read<PlayerProfile>("profile.bin")
        playerName = saved?.name ?: getString(R.string.default_name)
        playerGender = saved?.gender ?: getString(R.string.default_gender)
        playerStudentId = saved?.studentId ?: getString(R.string.default_student_id)
        playerPhone = saved?.phone ?: getString(R.string.default_phone)
        playerEmail = saved?.email ?: getString(R.string.default_email)
        playerHobby = saved?.hobby ?: getString(R.string.default_hobby)
    }

    override fun onDestroyView() {
        viewBinding = null
        super.onDestroyView()
    }
    private fun refreshPlayerInfo() {
        val emptyValue = getString(R.string.profile_not_set)
        binding.tvName.text = playerName
        binding.tvGreeting.text = getString(R.string.welcome_player, playerName)
        binding.tvMonogram.text = playerName.takeLast(1)
        binding.tvGender.text = playerGender.ifBlank { emptyValue }
        binding.tvStudentId.text = playerStudentId
        binding.tvPhone.text = playerPhone.ifBlank { emptyValue }
        binding.tvEmail.text = playerEmail.ifBlank { emptyValue }
        binding.tvHobby.text = playerHobby.ifBlank { emptyValue }
        binding.tvHighScore.text = getString(R.string.score_value, highScore)
    }
}
