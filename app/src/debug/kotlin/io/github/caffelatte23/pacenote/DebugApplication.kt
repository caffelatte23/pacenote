package io.github.caffelatte23.pacenote

import android.util.Log
import io.github.caffelatte23.pacenote.data.seedSamples
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DebugApplication : PacenoteApplication() {
    override val skipOnboarding = true

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(Dispatchers.IO).launch {
            val count = container.seedSamples(resources)
            Log.i("Pacenote", "Inserted $count sample routines")
        }
    }
}
