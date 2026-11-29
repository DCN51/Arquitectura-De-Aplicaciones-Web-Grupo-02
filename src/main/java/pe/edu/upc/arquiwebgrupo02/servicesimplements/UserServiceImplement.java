package pe.edu.upc.arquiwebgrupo02.servicesimplements;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.edu.upc.arquiwebgrupo02.dtos.CreateUserRequestDTO;
import pe.edu.upc.arquiwebgrupo02.dtos.UserUpdateRequestDTO;
import pe.edu.upc.arquiwebgrupo02.exceptions.ResourceNotFoundException;
import pe.edu.upc.arquiwebgrupo02.entities.Role;
import pe.edu.upc.arquiwebgrupo02.entities.Users;
import pe.edu.upc.arquiwebgrupo02.repositories.IRoleRepository;
import pe.edu.upc.arquiwebgrupo02.repositories.IUsuarioRepository;
import pe.edu.upc.arquiwebgrupo02.servicesinterfaces.ISuscripcionService;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserServiceImplement implements pe.edu.upc.arquiwebgrupo02.servicesinterfaces.IUserService {
    private final IUsuarioRepository usuarioRepository;
    private final IRoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ISuscripcionService suscripcionService;

    public UserServiceImplement(
            IUsuarioRepository usuarioRepository,
            IRoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            ISuscripcionService suscripcionService) {
        this.usuarioRepository = usuarioRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.suscripcionService = suscripcionService;
    }

    @Override
    @Transactional
    public Users registrar(CreateUserRequestDTO registro) {
        if (registro == null
                || isBlank(registro.getUsername())
                || isBlank(registro.getContrasena())
                || isBlank(registro.getNombres())
                || isBlank(registro.getApellidos())
                || isBlank(registro.getCorreoElectronico())
                || isBlank(registro.getTelefono())
                || registro.getFechaNacimiento() == null
                || isBlank(registro.getGenero())
                || registro.getRolId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Complete los datos obligatorios del registro"
            );
        }
        String username = registro.getUsername().trim();
        String email = registro.getCorreoElectronico().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El username ya está registrado");
        }
        if (usuarioRepository.existsByCorreoElectronico(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo electrónico ya está registrado");
        }

        Role role = roleRepository.findById(registro.getRolId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol indicado no existe"));
        String roleName = role.getRol().toUpperCase(Locale.ROOT);
        boolean psychologist = roleName.equals("PSICOLOGO") || roleName.equals("ROLE_PSICOLOGO");
        boolean patient = roleName.equals("PACIENTE") || roleName.equals("ROLE_PACIENTE");
        if (!psychologist && !patient) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El rol debe ser PSICOLOGO o PACIENTE"
            );
        }
        if (psychologist && (isBlank(registro.getNumeroColegiatura())
                || isBlank(registro.getEspecializacion())
                || registro.getAnosExperiencia() == null
                || registro.getAnosExperiencia() < 0)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El registro de psicólogo requiere colegiatura, especialización y años de experiencia válidos"
            );
        }

        Users user = new Users();
        user.setUsername(username);
        user.setRole(role);
        user.setNombres(registro.getNombres().trim());
        user.setApellidos(registro.getApellidos().trim());
        user.setCorreoElectronico(email);
        user.setPassword(passwordEncoder.encode(registro.getContrasena()));
        user.setTelefono(registro.getTelefono().trim());
        user.setFechaNacimiento(registro.getFechaNacimiento());
        user.setGenero(registro.getGenero().trim());
        user.setNumeroColegiatura(emptyToNull(registro.getNumeroColegiatura()));
        user.setEspecializacion(emptyToNull(registro.getEspecializacion()));
        user.setAnosExperiencia(registro.getAnosExperiencia());
        Users saved = usuarioRepository.save(user);

        if (patient) {
            suscripcionService.asignarPlanFree(saved);
        }
        return saved;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String emptyToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    @Override
    public void insert(Users usuario) {
        usuarioRepository.save(usuario);
    }

    @Override
    public List<Users> list() {
        return usuarioRepository.findAll();
    }

    @Override
    public void update(Users usuario) {
        usuarioRepository.save(usuario);
    }

    @Override
    public void delete(Long idUsuario) {
        usuarioRepository.deleteById(idUsuario);
    }
    @Override
    public Optional<Users> listId(Long id) {
        return usuarioRepository.findById(id);
    }

    @Override
    public Users usuarioActual(Authentication authentication) {
        if (authentication == null || isBlank(authentication.getName())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
        }
        return usuarioRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "El usuario de la sesión ya no existe"));
    }

    @Override
    public Users buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el usuario con el id: " + id));
    }

    @Override
    public Users buscarConPermiso(Long id, Users usuarioActual) {
        if (!esAdministrador(usuarioActual) && !usuarioActual.getId().equals(id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes ver o editar tus propios datos");
        }
        return buscarPorId(id);
    }

    @Override
    public List<Users> listarPorRolYEstado(Long roleId, String estadoCuenta) {
        return usuarioRepository.buscarPorRolYEstado(roleId, isBlank(estadoCuenta) ? null : estadoCuenta.trim());
    }

    @Override
    @Transactional
    public Users actualizar(Users usuario, UserUpdateRequestDTO datos) {
        if (!isBlank(datos.getFirstName())) usuario.setNombres(datos.getFirstName().trim());
        if (!isBlank(datos.getLastName())) usuario.setApellidos(datos.getLastName().trim());
        if (!isBlank(datos.getEmail())) {
            String email = datos.getEmail().trim().toLowerCase(Locale.ROOT);
            if (usuarioRepository.existsByCorreoElectronicoAndIdNot(email, usuario.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo electrónico ya está registrado");
            }
            usuario.setCorreoElectronico(email);
        }
        if (!isBlank(datos.getPassword())) usuario.setPassword(passwordEncoder.encode(datos.getPassword()));
        if (!isBlank(datos.getPhone())) usuario.setTelefono(datos.getPhone().trim());
        if (datos.getBirthDate() != null) usuario.setFechaNacimiento(datos.getBirthDate());
        if (!isBlank(datos.getGender())) usuario.setGenero(datos.getGender().trim());
        return usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public Users desactivar(Long id) {
        Users usuario = buscarPorId(id);
        if (!usuario.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya está inactiva");
        }
        usuario.setEstadoCuenta("INACTIVO");
        return usuarioRepository.save(usuario);
    }

    @Override
    public boolean esPaciente(Users usuario) {
        return tieneRol(usuario, "PACIENTE");
    }

    @Override
    public boolean esPsicologo(Users usuario) {
        return tieneRol(usuario, "PSICOLOGO");
    }

    @Override
    public boolean esAdministrador(Users usuario) {
        return tieneRol(usuario, "ADMINISTRADOR");
    }

    @Override
    public String nombreCompleto(Users usuario) {
        if (usuario == null) {
            return null;
        }
        return (usuario.getNombres() + " " + usuario.getApellidos()).trim();
    }

    private boolean tieneRol(Users usuario, String rol) {
        if (usuario == null || usuario.getRole() == null || usuario.getRole().getRol() == null) {
            return false;
        }
        String nombre = usuario.getRole().getRol().toUpperCase(Locale.ROOT);
        return nombre.equals(rol) || nombre.equals("ROLE_" + rol);
    }
}
