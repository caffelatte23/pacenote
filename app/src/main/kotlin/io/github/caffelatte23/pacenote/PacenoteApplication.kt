package io.github.caffelatte23.pacenote

import android.app.Application
import io.github.caffelatte23.pacenote.data.DataContainer

open class PacenoteApplication : Application() {
    val container by lazy { DataContainer(this) }
}
