package pe.edu.upc.safelab

import org.junit.Assert.assertEquals
import org.junit.Test
import pe.edu.upc.safelab.shared.domain.model.AppModule
import pe.edu.upc.safelab.shared.domain.model.MobileTab

class MobileNavigationTest {
    @Test fun `bottom navigation has five destinations without a create button`() {
        assertEquals(5, MobileTab.entries.size)
        assertEquals(listOf("Home", "Sensors", "Alerts", "Equipment", "More"),
            MobileTab.entries.map { it.label("EN") })
    }

    @Test fun `mobile labels switch to Spanish`() {
        assertEquals(listOf("Inicio", "Sensores", "Alertas", "Equipos", "Más"),
            MobileTab.entries.map { it.label("ES") })
    }

    @Test fun `all nine operational modules remain present`() {
        val expectedModules = setOf(
            AppModule.DASHBOARD_OVERVIEW,
            AppModule.MONITORING_ORGANIZATION,
            AppModule.SENSOR_MONITORING,
            AppModule.ALERTS_INCIDENTS,
            AppModule.EQUIPMENT_MAINTENANCE,
            AppModule.REPORTING_COMPLIANCE,
            AppModule.ENVIRONMENTAL_COMPLIANCE,
            AppModule.REMOTE_ACTUATION,
            AppModule.AUDIT_TRACEABILITY
        )

        val actualModules = AppModule.entries
            .filter { it != AppModule.IDENTITY_ACCESS }
            .toSet()

        assertEquals(expectedModules, actualModules)
    }
}
