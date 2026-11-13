package com.example.liushimin2024110523.exp04

import android.content.Context
import android.system.ErrnoException
import android.system.Os
import android.util.Log
import java.io.FileNotFoundException
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable

data class PlayerProfile(
    val name: String,
    val gender: String,
    val studentId: String,
    val phone: String,
    val email: String,
    val hobby: String
) : Serializable {
    private companion object {
        const val serialVersionUID = 1L
    }
}

data class GameHistory(
    val game: CardMatchingGame,
    val attempts: Int,
    val bestScore: Int,
    val feedback: GameFeedback
) : Serializable {
    private companion object {
        const val serialVersionUID = 1L
    }
}

enum class GameFeedback(val message: Int) {
    READY(R.string.game_ready),
    WON(R.string.game_won_status),
    MISMATCH(R.string.game_mismatch),
    MATCH(R.string.game_match),
    SECOND(R.string.game_pick_second),
    THIRD(R.string.game_pick_third)
}

class ExperimentStore(private val context: Context) {
    inline fun <reified T : Serializable> read(filename: String): T? =
        readObject(filename) as? T

    fun readObject(filename: String): Any? {
        return try {
            context.openFileInput(filename).use { input ->
                ObjectInputStream(input).use { it.readObject() }
            }
        } catch (_: FileNotFoundException) {
            null
        } catch (error: IOException) {
            Log.w("ExperimentStore", "Could not read $filename", error)
            null
        } catch (error: ClassNotFoundException) {
            Log.w("ExperimentStore", "Unknown data type in $filename", error)
            null
        }
    }

    fun write(filename: String, state: Serializable): Boolean {
        val temporary = "$filename.tmp"
        return try {
            context.openFileOutput(temporary, Context.MODE_PRIVATE).use { file ->
                ObjectOutputStream(file).use { output ->
                    output.writeObject(state)
                    output.flush()
                    file.fd.sync()
                }
            }
            Os.rename(context.getFileStreamPath(temporary).path, context.getFileStreamPath(filename).path)
            true
        } catch (error: IOException) {
            Log.e("ExperimentStore", "Could not write $filename", error)
            false
        } catch (error: ErrnoException) {
            Log.e("ExperimentStore", "Could not replace $filename", error)
            false
        } finally {
            context.deleteFile(temporary)
        }
    }
}
