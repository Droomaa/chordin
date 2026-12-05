package com.chordin.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import org.junit.rules.ExternalResource

/**
 * Membuat ViewModel di [ViewModelStore] dan membersihkannya setelah tes, sehingga `viewModelScope`
 * dibatalkan sebelum Dispatchers.Main di-reset (tanpa ini koleksi Flow bocor ke tes berikutnya).
 */
class ViewModelsRule : ExternalResource() {
    private val store = ViewModelStore()
    private var count = 0

    fun <T : ViewModel> create(type: Class<T>, build: () -> T): T {
        val factory = object : ViewModelProvider.Factory {
            override fun <V : ViewModel> create(modelClass: Class<V>, extras: CreationExtras): V =
                modelClass.cast(build())!!
        }
        return ViewModelProvider(store, factory)["vm${count++}", type]
    }

    inline fun <reified T : ViewModel> create(noinline build: () -> T): T = create(T::class.java, build)

    override fun after() = store.clear()
}
