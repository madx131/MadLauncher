package com.madlauncher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import com.madlauncher.data.LauncherViewModel

/** Share target. A search link shared from the browser comes back into the Search Creator. */
class SearchCaptureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        val app = application
        if (app is MadApp && text.isNotBlank()) {
            app.store.pendingSearchLink = text
            runCatching {
                ViewModelProvider(app)[LauncherViewModel::class.java].onSearchLinkShared(text)
            }
        }
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}
