package com.example.liushimin2024110523.exp04

import android.view.View
import android.widget.Toast
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.recyclerview.widget.GridLayoutManager
import androidx.fragment.app.Fragment
import com.example.liushimin2024110523.exp04.databinding.ActivityMemoryGameBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Controller: the model owns matching and scoring; the views only draw its current state. */
class TwoCardGameFragment : MemoryGameFragment(2)

class ThreeCardGameFragment : MemoryGameFragment(3)

abstract class MemoryGameFragment(private val matchSize: Int) : Fragment(R.layout.activity_memory_game) {
    private var viewBinding: ActivityMemoryGameBinding? = null
    private val binding get() = checkNotNull(viewBinding)
    private lateinit var store: ExperimentStore
    private val filename get() = "game-$matchSize.bin"
    private lateinit var game: CardMatchingGame
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cardAdapter: CardAdapter
    private var attempts = 0
    private var bestScore = 0
    private var feedback = GameFeedback.READY
    private var resultDialog: androidx.appcompat.app.AlertDialog? = null
    private val hideMismatch = Runnable {
        game.dismissMismatch()
        feedback = GameFeedback.READY
        saveGame()
        render()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewBinding = ActivityMemoryGameBinding.bind(view)
        store = ExperimentStore(requireContext())
        val saved = store.read<GameHistory>(filename)?.takeIf { it.game.matchSize == matchSize }
        game = saved?.game ?: CardMatchingGame(CARD_COUNT, matchSize)
        attempts = saved?.attempts ?: 0
        bestScore = saved?.bestScore ?: 0
        feedback = saved?.feedback ?: GameFeedback.READY
        binding.tvGameTitle.setText(if (matchSize == 2) R.string.tab_two_cards else R.string.tab_three_cards)
        binding.tvGameSubtitle.text = getString(R.string.mode_subtitle, matchSize)
        binding.tvGameRule.text = getString(R.string.mode_rule, matchSize)
        binding.gridCards.contentDescription = getString(R.string.mode_board, CARD_COUNT, matchSize)
        buildCards()
        render(animateChanges = false)
        if (game.hasPendingMismatch) handler.postDelayed(hideMismatch, MISMATCH_PREVIEW_MS)
        binding.btnRestart.pressFeedback()
        binding.btnExit.pressFeedback()
        binding.btnBack.pressFeedback()
        binding.btnRestart.setOnClickListener {
            val hasProgress = attempts > 0 || (0 until game.cardCount).any { game.cardAtIndex(it).isChosen }
            if (hasProgress && !game.isComplete) {
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.restart_title)
                    .setMessage(R.string.restart_message)
                    .setNegativeButton(R.string.keep_playing, null)
                    .setPositiveButton(R.string.restart_confirm) { _, _ -> startNewGame() }
                    .show()
            } else startNewGame()
        }
        binding.btnExit.setOnClickListener { finishGame() }
        binding.btnBack.setOnClickListener { finishGame() }
        binding.btnRules.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.game_rules_title)
                .setMessage(getString(R.string.mode_rules, CARD_COUNT, matchSize, CARD_COUNT / matchSize)).setPositiveButton(R.string.got_it, null).show()
        }
    }

    private fun startNewGame() {
        handler.removeCallbacksAndMessages(null)
        resultDialog?.dismiss()
        resultDialog = null
        game.reset()
        attempts = 0
        feedback = GameFeedback.READY
        saveGame()
        buildCards()
        render(animateChanges = false)
    }

    private fun buildCards() {
        val columns = resources.getInteger(R.integer.board_columns)
        binding.gridCards.layoutManager = GridLayoutManager(requireContext(), columns)
        binding.gridCards.isNestedScrollingEnabled = false
        binding.gridCards.itemAnimator = null
        cardAdapter = CardAdapter(game, ::chooseCard)
        binding.gridCards.adapter = cardAdapter
    }

    private fun chooseCard(index: Int) {
        if (game.hasPendingMismatch || game.isComplete || game.cardAtIndex(index).isMatched) return
        val card = game.cardAtIndex(index)
        val wasChosen = card.isChosen
        val selectionCount = game.selectedCount
        game.chooseCardAtIndex(index)
        if (selectionCount == game.matchSize - 1 && !wasChosen) attempts++
        feedback = when {
            game.isComplete -> GameFeedback.WON
            game.hasPendingMismatch -> GameFeedback.MISMATCH
            card.isMatched -> GameFeedback.MATCH
            wasChosen && game.selectedCount == 0 -> GameFeedback.READY
            game.selectedCount == 2 -> GameFeedback.THIRD
            else -> GameFeedback.SECOND
        }
        bestScore = maxOf(bestScore, game.score)
        saveGame()
        render()
        if (game.hasPendingMismatch) {
            handler.removeCallbacks(hideMismatch)
            handler.postDelayed(hideMismatch, MISMATCH_PREVIEW_MS)
        }
        if (game.isComplete) showResult()
    }

    private fun render(animateChanges: Boolean = true) {
        if (animateChanges) cardAdapter.refreshCards()
        else cardAdapter.notifyDataSetChanged()
        binding.tvScore.text = getString(R.string.score_value, game.score)
        binding.tvPairs.text = getString(R.string.pairs_value, game.matchedGroups, game.cardCount / game.matchSize)
        binding.tvAttempts.text = getString(R.string.attempts_value, attempts)
        binding.tvFeedback.text = if (feedback == GameFeedback.SECOND) {
            getString(R.string.mode_pick_second, matchSize - 1)
        } else {
            getString(feedback.message)
        }
    }

    private fun saveGame() {
        if (!store.write(filename, GameHistory(game, attempts, bestScore, feedback))) {
            Toast.makeText(requireContext(), R.string.save_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showResult() {
        if (resultDialog?.isShowing == true) return
        resultDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.game_win)
            .setMessage(getString(R.string.game_result, game.score, bestScore, attempts))
            .setPositiveButton(R.string.game_again) { _, _ -> startNewGame() }
            .setNegativeButton(R.string.btn_exit) { _, _ -> finishGame() }
            .show()
    }

    private fun finishGame() {
        (requireActivity() as MainActivity).selectPage(0)
    }

    override fun onDestroyView() {
        handler.removeCallbacksAndMessages(null)
        resultDialog?.dismiss()
        resultDialog = null
        binding.gridCards.adapter = null
        viewBinding = null
        super.onDestroyView()
    }

    companion object {
        private const val CARD_COUNT = 24
        private const val MISMATCH_PREVIEW_MS = 600L
    }
}
