package com.example.data.ai

import android.content.Context
import java.io.File

object GemmaModelSpec {
    const val DISPLAY_NAME = "Gemma 4 E2B (All-in-One: Chat + Vision + Audio Input)"
    const val SHORT_NAME = "Gemma 4 E2B"
    const val FILE_NAME = "gemma-4-E2B-it.litertlm"
    const val APPROX_SIZE_LABEL = "~2.58 GB"
    const val APPROX_SIZE_BYTES = 2_481_831_936L
    const val MIN_REQUIRED_FREE_BYTES = 3_758_096_384L // 3.5 GiB
    const val MIN_VALID_FILE_BYTES = 1_500_000_000L // Reject truncated/corrupted downloads
    const val MAGIC_HEADER = "LITERTLM"
    const val HUGGING_FACE_REPO = "litert-community/gemma-4-E2B-it-litert-lm"
    const val DIRECT_DOWNLOAD_URL =
        "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
    const val BADGE_TEXT =
        "Under 5 GB • Single-Model Offline Agent • Image + Voice Input + Fast Chat"

    fun modelsDir(context: Context): File =
        File(context.filesDir, "models").apply { mkdirs() }

    fun modelFile(context: Context): File =
        File(modelsDir(context), FILE_NAME)

    fun partFile(context: Context): File =
        File(modelsDir(context), "$FILE_NAME.part")
}
