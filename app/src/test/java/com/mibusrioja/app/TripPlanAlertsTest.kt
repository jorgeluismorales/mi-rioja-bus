package com.mibusrioja.app

import com.mibusrioja.app.domain.model.Alert
import com.mibusrioja.app.domain.model.BusLine
import com.mibusrioja.app.domain.model.RouteNode
import com.mibusrioja.app.domain.model.TripPlan
import com.mibusrioja.app.domain.model.TripStep
import com.mibusrioja.app.domain.model.TripStepType
import com.mibusrioja.app.domain.model.activeAlertMetersByStep
import com.mibusrioja.app.domain.model.alertTargets
import com.mibusrioja.app.domain.model.hasActiveAlerts
import com.mibusrioja.app.domain.model.watchesBus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripPlanAlertsTest {

    private val linea11 = BusLine("11", "Línea 11")
    private val linea22 = BusLine("22", "Línea 22")
    private val subida = RouteNode(-29.39, -66.82, esParada = true, codParada = "p-subida")
    private val transbordo = RouteNode(-29.42, -66.86, esParada = true, codParada = "p-transbordo")
    private val bajada = RouteNode(-29.43, -66.87, esParada = true, codParada = "p-bajada")

    private val directo = TripPlan(
        listOf(
            TripStep(TripStepType.CAMINAR, instruccion = "Caminá"),
            TripStep(TripStepType.TOMAR_COLECTIVO, linea11, subida, bajada, "Tomá la 11"),
            TripStep(TripStepType.LLEGAR, instruccion = "Llegaste")
        )
    )

    private val conTransbordo = TripPlan(
        listOf(
            TripStep(TripStepType.TOMAR_COLECTIVO, linea11, subida, transbordo, "Tomá la 11"),
            TripStep(TripStepType.TRANSBORDO, linea22, transbordo, transbordo, "Transbordo"),
            TripStep(TripStepType.TOMAR_COLECTIVO, linea22, transbordo, bajada, "Tomá la 22"),
            TripStep(TripStepType.LLEGAR, instruccion = "Llegaste")
        )
    )

    private fun alerta(linea: BusLine, parada: RouteNode, activa: Boolean = true) = Alert(
        codLinea = linea.codLinea,
        lineaDescripcion = linea.descripcion,
        codParada = parada.codParada!!,
        paradaDescripcion = "",
        distanciaMetros = 100,
        latParada = parada.lat,
        lngParada = parada.lng,
        activa = activa
    )

    @Test
    fun `un viaje directo lleva alerta solo en la bajada`() {
        assertEquals(listOf(linea11 to bajada), directo.alertTargets())
    }

    @Test
    fun `un viaje con transbordo lleva alerta en el transbordo y en la bajada`() {
        assertEquals(listOf(linea11 to transbordo, linea22 to bajada), conTransbordo.alertTargets())
    }

    @Test
    fun `el viaje figura con alertas mientras existan y estén activas`() {
        assertTrue(directo.hasActiveAlerts(listOf(alerta(linea11, bajada))))
    }

    @Test
    fun `al eliminar la alerta el viaje deja de figurar con alertas`() {
        assertFalse(directo.hasActiveAlerts(emptyList()))
        assertFalse(directo.hasActiveAlerts(listOf(alerta(linea22, bajada), alerta(linea11, subida))))
    }

    @Test
    fun `una alerta pausada no cuenta como activada`() {
        assertFalse(directo.hasActiveAlerts(listOf(alerta(linea11, bajada, activa = false))))
    }

    @Test
    fun `con transbordo hacen falta las dos alertas`() {
        assertFalse(conTransbordo.hasActiveAlerts(listOf(alerta(linea22, bajada))))
        assertTrue(conTransbordo.hasActiveAlerts(listOf(alerta(linea22, bajada), alerta(linea11, transbordo))))
    }

    @Test
    fun `un viaje sin paradas con codigo no figura con alertas`() {
        val sinCodigo = TripPlan(
            listOf(TripStep(TripStepType.TOMAR_COLECTIVO, linea11, subida, bajada.copy(codParada = null), "Tomá la 11"))
        )
        assertFalse(sinCodigo.hasActiveAlerts(listOf(alerta(linea11, bajada))))
    }

    @Test
    fun `el transbordo muestra la distancia de su alerta solo si esta activa`() {
        assertEquals(emptyMap<Int, Int>(), conTransbordo.activeAlertMetersByStep(emptyList()))
        assertEquals(
            emptyMap<Int, Int>(),
            conTransbordo.activeAlertMetersByStep(listOf(alerta(linea11, transbordo, activa = false)))
        )
        val editada = alerta(linea11, transbordo).copy(distanciaMetros = 200)
        assertEquals(
            mapOf(1 to 200, 2 to 100),
            conTransbordo.activeAlertMetersByStep(listOf(editada, alerta(linea22, bajada)))
        )
    }

    @Test
    fun `una alerta de un interno puntual no cuenta como alerta del viaje`() {
        val soloInterno22 = alerta(linea11, bajada).copy(interno = "22")
        assertFalse(directo.hasActiveAlerts(listOf(soloInterno22)))
        assertEquals(emptyMap<Int, Int>(), directo.activeAlertMetersByStep(listOf(soloInterno22)))
    }

    @Test
    fun `una alerta sin interno avisa por cualquier colectivo y una con interno solo por ese`() {
        assertTrue(watchesBus(null, "47"))
        assertTrue(watchesBus("22", "22"))
        assertTrue(watchesBus(" 22", "22 "))
        assertFalse(watchesBus("22", "47"))
        assertFalse(watchesBus("2", "22"))
    }
}
