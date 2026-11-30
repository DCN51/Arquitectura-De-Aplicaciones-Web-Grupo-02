package pe.edu.upc.arquiwebgrupo02.servicesimplements;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;
import pe.edu.upc.arquiwebgrupo02.entities.CatalogoPlan;
import pe.edu.upc.arquiwebgrupo02.entities.SesionClinica;
import pe.edu.upc.arquiwebgrupo02.entities.Users;
import pe.edu.upc.arquiwebgrupo02.repositories.IDiagnosticoClinicoRepository;
import pe.edu.upc.arquiwebgrupo02.repositories.ISesionClinicaRepository;
import pe.edu.upc.arquiwebgrupo02.repositories.IUsuarioRepository;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.ICorreoService;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.ISesionClinicaService;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.ISuscripcionService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
public class SesionClinicaServiceImplement implements ISesionClinicaService {
    private static final Logger log = LoggerFactory.getLogger(SesionClinicaServiceImplement.class);
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ISesionClinicaRepository scR;
    private final IDiagnosticoClinicoRepository dcR;
    private final IUsuarioRepository uR;
    private final ICorreoService correoService;
    private final ISuscripcionService sS;

    public SesionClinicaServiceImplement(ISesionClinicaRepository scR, IDiagnosticoClinicoRepository dcR,
                                         IUsuarioRepository uR, ICorreoService correoService,
                                         ISuscripcionService sS) {
        this.scR = scR;
        this.dcR = dcR;
        this.uR = uR;
        this.correoService = correoService;
        this.sS = sS;
    }

    @Override
    public SesionClinica iniciar(SesionClinica s) {
        if (scR.buscarEnCursoPorUsuario(s.getUsuario().getId()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya tienes una sesión en curso");
        }

        // Plan del paciente: límite de sesiones al mes (-1 = ilimitadas)
        CatalogoPlan plan = sS.planActivoDe(s.getUsuario().getId());
        int limite = plan.getLimiteSesionesMes();
        if (limite > 0 && scR.contarSesionesDelMes(s.getUsuario().getId()) >= limite) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Alcanzaste el límite de " + limite + " sesiones al mes de tu plan");
        }

        s.setSesionClinicaId(null);
        s.setFechaHoraInicio(LocalDateTime.now());
        s.setFechaHoraFin(null);
        s.setEstado("en_curso");
        s.setNivelUrgencia("bajo");
        s.setRequiereDerivacion(false);
        s.setEmocionDetectada(null);
        s.setResumenIa(null);

        return scR.save(s);
    }

    @Override
    public SesionClinica finalizar(Long sesionClinicaId, SesionClinica datos) {
        SesionClinica actual = scR.findById(sesionClinicaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sesión no encontrada"));

        if (!"en_curso".equals(actual.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sesión ya fue finalizada");
        }

        String urgencia = datos.getNivelUrgencia() == null ? actual.getNivelUrgencia() : datos.getNivelUrgencia().toLowerCase();
        if (!List.of("bajo", "medio", "alto", "critico").contains(urgencia)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nivel de urgencia inválido (bajo, medio, alto, critico)");
        }

        actual.setFechaHoraFin(LocalDateTime.now());
        actual.setEmocionDetectada(datos.getEmocionDetectada());
        actual.setResumenIa(datos.getResumenIa());
        actual.setNivelUrgencia(urgencia);

        // Plan del paciente: solo se deriva si el plan incluye derivación
        CatalogoPlan plan = sS.planActivoDe(actual.getUsuario().getId());
        boolean derivar = plan.isPermiteDerivacion()
                && (Boolean.TRUE.equals(datos.getRequiereDerivacion())
                || urgencia.equals("alto") || urgencia.equals("critico"));
        actual.setRequiereDerivacion(derivar);

        actual.setEstado("finalizada");
        SesionClinica guardada = scR.save(actual);

        if (derivar) {
            notificarDerivacion(guardada);
        }
        return guardada;
    }

    private void notificarDerivacion(SesionClinica s) {
        try {
            List<String> correos = uR.findAll().stream()
                    .filter(u -> u.getRole() != null && "ROLE_PSICOLOGO".equalsIgnoreCase(u.getRole().getRol()))
                    .map(Users::getCorreoElectronico)
                    .filter(c -> c != null && !c.isBlank())
                    .toList();
            if (correos.isEmpty()) {
                log.warn("No hay psicólogos con correo para notificar la sesión {}", s.getSesionClinicaId());
                return;
            }
            Users paciente = s.getUsuario();
            String apellidos = paciente.getApellidos() != null ? " " + paciente.getApellidos() : "";
            String nombre = HtmlUtils.htmlEscape(paciente.getNombres() + apellidos);
            String urgencia = HtmlUtils.htmlEscape(s.getNivelUrgencia());
            String fecha = s.getFechaHoraFin().format(FORMATO_FECHA);
            String asunto = "Derivación requerida: urgencia " + s.getNivelUrgencia();
            String html = "<h2>Nueva sesión que requiere derivación</h2>"
                    + "<p><strong>Paciente:</strong> " + nombre + "</p>"
                    + "<p><strong>Urgencia:</strong> " + urgencia + "</p>"
                    + "<p><strong>Fecha:</strong> " + fecha + "</p>";
            correoService.enviar(correos, asunto, html);
        } catch (Exception e) {
            log.error("No se pudo notificar la derivación de la sesión {}: {}", s.getSesionClinicaId(), e.getMessage());
        }
    }

    @Override
    public Optional<SesionClinica> listId(Long sesionClinicaId) {
        return scR.findById(sesionClinicaId);
    }

    @Override
    public List<SesionClinica> historialPorUsuario(Long usuarioId) {
        return scR.buscarHistorialPorUsuario(usuarioId);
    }

    @Override
    public List<SesionClinica> listarQueRequierenDerivacion() {
        return scR.buscarQueRequierenDerivacion();
    }

    @Override
    public void delete(Long sesionClinicaId) {
        SesionClinica s = scR.findById(sesionClinicaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sesión no encontrada"));
        if ("en_curso".equals(s.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes eliminar una sesión en curso");
        }
        if (dcR.buscarPorSesion(sesionClinicaId) != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No puedes eliminar una sesión que ya tiene un diagnóstico");
        }
        scR.deleteById(sesionClinicaId);
    }
}