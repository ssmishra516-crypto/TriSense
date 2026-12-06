package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val TAG = "AudioCaptureController"

class AudioCaptureController(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentOutputFile: File? = null

    fun startRecording(): Result<File> {
        return try {
            stopPlayback()
            releaseRecorder()

            val dir = File(context.cacheDir, "audio").apply { mkdirs() }
            val outFile = File(dir, "voice_pulse_${System.currentTimeMillis()}.m4a")
            currentOutputFile = outFile

            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            Result.success(outFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start microphone recording", e)
            releaseRecorder()
            Result.failure(e)
        }
    }

    fun getNormalizedAmplitude(): Float {
        return try {
            val raw = recorder?.maxAmplitude ?: 0
            (raw / 24_000f).coerceIn(0.10f, 1.0f)
        } catch (_: Exception) {
            0.12f
        }
    }

    fun stopRecording(): File? {
        val file = currentOutputFile
        try {
            recorder?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "MediaRecorder stop threw (recording may have been very short)", e)
        } finally {
            releaseRecorder()
        }
        return file?.takeIf { it.exists() && it.length() > 0L }
    }

    fun playFile(filePath: String, onCompleted: () -> Unit): Result<Unit> {
        return try {
            stopPlayback()
            val mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                    onCompleted()
                }
                start()
            }
            player = mediaPlayer
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play audio file", e)
            stopPlayback()
            Result.failure(e)
        }
    }

    fun stopPlayback() {
        try {
            player?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            player = null
        }
    }

    fun releaseAll() {
        stopPlayback()
        releaseRecorder()
    }

    private fun releaseRecorder() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        } finally {
            recorder = null
        }
    }
}
