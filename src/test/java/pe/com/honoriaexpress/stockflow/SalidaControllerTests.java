package pe.com.honoriaexpress.stockflow;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import pe.com.honoriaexpress.stockflow.controller.SalidaController;
import pe.com.honoriaexpress.stockflow.entity.Salida;
import pe.com.honoriaexpress.stockflow.service.SalidaService;
import pe.com.honoriaexpress.stockflow.service.TurnoService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SalidaControllerTests {
    @Test void formularioAceptaTurnoPeroNoPermiteAlterarImportesNiEstadoDeCobro() {
        var controller = new SalidaController(mock(SalidaService.class), mock(TurnoService.class),
                mock(pe.com.honoriaexpress.stockflow.service.ConsultaSalidasService.class),
                mock(pe.com.honoriaexpress.stockflow.service.ExportacionSalidasService.class));
        var salida = new Salida();
        salida.setCuotaAgencia(new java.math.BigDecimal("10.00"));
        salida.setEstadoCuota(pe.com.honoriaexpress.stockflow.entity.EstadoCuota.PENDIENTE);
        var binder = new org.springframework.web.bind.WebDataBinder(salida, "salida");
        controller.protegerDatosFinancieros(binder);
        var campos = new org.springframework.beans.MutablePropertyValues();
        campos.add("turno.id", "12");
        campos.add("cantidadPasajeros", "3");
        campos.add("cuotaAgencia", "0.01");
        campos.add("estadoCuota", "PAGADA");
        campos.add("montoRecaudado", "9999.00");
        campos.add("turno.rutaOperativa", "Ruta manipulada");
        binder.bind(campos);

        assertFalse(binder.getBindingResult().hasErrors());
        assertEquals(12L, salida.getTurno().getId());
        assertEquals(3, salida.getCantidadPasajeros());
        assertNull(salida.getTurno().getRutaOperativa());
        assertEquals(new java.math.BigDecimal("10.00"), salida.getCuotaAgencia());
        assertEquals(pe.com.honoriaexpress.stockflow.entity.EstadoCuota.PENDIENTE, salida.getEstadoCuota());
        assertNull(salida.getMontoRecaudado());
        assertEquals(java.util.Set.of("cuotaAgencia", "estadoCuota", "montoRecaudado", "turno.rutaOperativa"),
                java.util.Set.of(binder.getBindingResult().getSuppressedFields()));
    }

    @Test void creacionConservaMensajeAunqueSaveAsigneId() {
        var service = mock(SalidaService.class);
        var controller = new SalidaController(service, mock(TurnoService.class),
                mock(pe.com.honoriaexpress.stockflow.service.ConsultaSalidasService.class),
                mock(pe.com.honoriaexpress.stockflow.service.ExportacionSalidasService.class));
        var salida = new Salida();
        when(service.guardar(salida)).thenAnswer(invocation -> { salida.setId(1L); return salida; });
        var flash = new RedirectAttributesModelMap();
        assertEquals("redirect:/salidas", controller.guardar(salida,
                new BeanPropertyBindingResult(salida, "salida"), new ExtendedModelMap(), flash));
        assertEquals("Salida registrada correctamente.", flash.getFlashAttributes().get("mensaje"));
    }

    @Test void conflictoDePersistenciaVuelveAlFormularioSinMensajeTecnico() {
        var service = mock(SalidaService.class);
        var controller = new SalidaController(service, mock(TurnoService.class),
                mock(pe.com.honoriaexpress.stockflow.service.ConsultaSalidasService.class),
                mock(pe.com.honoriaexpress.stockflow.service.ExportacionSalidasService.class));
        var salida = new Salida();
        when(service.guardar(salida)).thenThrow(new DataIntegrityViolationException("SQL interno"));
        var errors = new BeanPropertyBindingResult(salida, "salida");
        var model = new ExtendedModelMap();
        assertEquals("salidas/formulario", controller.guardar(salida, errors, model,
                new RedirectAttributesModelMap()));
        assertTrue(errors.hasGlobalErrors());
        assertFalse(errors.getGlobalError().getDefaultMessage().contains("SQL interno"));
        assertTrue(model.containsAttribute("turnos"));
    }
}
