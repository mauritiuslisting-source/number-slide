package com.eb.numberslide

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class Best(val moves: Int, val timeMs: Long)

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("number_slide", Context.MODE_PRIVATE)

    var board by mutableStateOf(Board.solved(4)); private set
    var moves by mutableStateOf(0); private set
    var elapsedMs by mutableLongStateOf(0L); private set
    var won by mutableStateOf(false); private set
    var newRecord by mutableStateOf(false); private set
    var best by mutableStateOf<Best?>(null); private set
    var musicOn by mutableStateOf(prefs.getBoolean("music_on", true)); private set

    var soundsOn by mutableStateOf(prefs.getBoolean("sounds_on", true)); private set

    /** Set by the activity to play a sound whenever tiles slide. */
    var onSlide: (() -> Unit)? = null

    fun toggleSounds() {
        soundsOn = !soundsOn
        prefs.edit().putBoolean("sounds_on", soundsOn).apply()
    }

    fun toggleMusic() {
        musicOn = !musicOn
        prefs.edit().putBoolean("music_on", musicOn).apply()
    }

    val size: Int get() = board.size

    // Timer: time banked from earlier running periods + the start of the current one.
    private var bankedMs = 0L
    private var runningSince: Long? = null
    private var paused = false
    private var ticker: Job? = null

    init {
        if (!restore()) newGame(prefs.getInt("size", 4))
    }

    fun newGame(size: Int = this.size) {
        board = Board.shuffled(size)
        moves = 0
        won = false
        newRecord = false
        bankedMs = 0L
        runningSince = null
        elapsedMs = 0L
        stopTicker()
        best = loadBest(size)
        prefs.edit().putInt("size", size).apply()
        save()
    }

    fun tap(index: Int) {
        if (won) return
        val (next, moved) = board.slide(index)
        if (moved == 0) return
        board = next
        moves += moved
        onSlide?.invoke()
        if (runningSince == null && !paused) startClock()
        if (board.isSolved) finish()
    }

    fun swipe(dir: Direction) {
        board.tileForSwipe(dir)?.let(::tap)
    }

    /** Called when the app goes to the background. */
    fun pause() {
        paused = true
        runningSince?.let { bankedMs += SystemClock.elapsedRealtime() - it }
        val wasRunning = runningSince != null
        runningSince = null
        stopTicker()
        elapsedMs = bankedMs
        save(wasRunning)
    }

    /** Called when the app comes back. The clock restarts only if a game was in progress. */
    fun resume() {
        paused = false
        if (!won && moves > 0 && prefs.getBoolean("running", false)) startClock()
    }

    private fun startClock() {
        runningSince = SystemClock.elapsedRealtime()
        stopTicker()
        ticker = viewModelScope.launch {
            while (isActive) {
                elapsedMs = currentElapsed()
                delay(100)
            }
        }
    }

    private fun currentElapsed(): Long =
        bankedMs + (runningSince?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun finish() {
        bankedMs = currentElapsed()
        runningSince = null
        stopTicker()
        elapsedMs = bankedMs
        won = true
        val prev = loadBest(size)
        if (prev == null || moves < prev.moves || (moves == prev.moves && elapsedMs < prev.timeMs)) {
            newRecord = true
            best = Best(moves, elapsedMs)
            prefs.edit()
                .putInt("best_moves_$size", moves)
                .putLong("best_time_$size", elapsedMs)
                .apply()
        }
        save()
    }

    private fun loadBest(size: Int): Best? {
        val m = prefs.getInt("best_moves_$size", -1)
        return if (m < 0) null else Best(m, prefs.getLong("best_time_$size", 0L))
    }

    private fun save(running: Boolean = runningSince != null) {
        prefs.edit()
            .putInt("game_size", board.size)
            .putString("game_tiles", board.tiles.joinToString(","))
            .putInt("game_moves", moves)
            .putLong("game_time", currentElapsed())
            .putBoolean("game_won", won)
            .putBoolean("running", running)
            .apply()
    }

    private fun restore(): Boolean {
        val s = prefs.getInt("game_size", 0)
        val t = prefs.getString("game_tiles", null) ?: return false
        return try {
            val tiles = t.split(",").map { it.toInt() }
            val b = Board(s, tiles)
            if (tiles.sorted() != (0 until s * s).toList()) return false
            board = b
            moves = prefs.getInt("game_moves", 0)
            bankedMs = prefs.getLong("game_time", 0L)
            elapsedMs = bankedMs
            won = prefs.getBoolean("game_won", false)
            best = loadBest(s)
            true
        } catch (e: Exception) {
            false
        }
    }
}
