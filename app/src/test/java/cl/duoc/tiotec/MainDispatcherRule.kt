package cl.duoc.tiotec

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Regla para probar ViewModels.
 * viewModelScope usa Dispatchers.Main, que en el PC (sin Android) no existe.
 * Antes de cada prueba lo reemplazamos por un despachador de pruebas, y al terminar lo restauramos.
 * Con runTest + advanceUntilIdle() las corrutinas (y los delay) terminan al instante.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
