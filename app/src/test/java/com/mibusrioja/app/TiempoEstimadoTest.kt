package com.mibusrioja.app

import com.mibusrioja.app.domain.model.TiempoEstimado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TiempoEstimadoTest {

    @Test
    fun `calcula los minutos faltantes`() {
        assertNull(TiempoEstimado(null, null).minutosFaltantes)
        assertEquals(0, TiempoEstimado(45, "1").minutosFaltantes)
        assertEquals(1, TiempoEstimado(90, "1").minutosFaltantes)
        assertEquals(10, TiempoEstimado(600, "1").minutosFaltantes)
    }
}
