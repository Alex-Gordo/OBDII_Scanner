package dev.is300h.obd.ui

import android.content.Context
import android.content.Intent
import java.io.File

/** Opens the share sheet for [file]. */
internal fun Context.share(viewModel: ObdViewModel, file: File, mime: String, title: String) =
    startActivity(Intent.createChooser(viewModel.shareFile(file, mime), title))
