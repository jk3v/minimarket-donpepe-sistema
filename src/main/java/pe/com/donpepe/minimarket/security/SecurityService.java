package pe.com.donpepe.minimarket.security;

import com.google.common.base.Preconditions;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.com.donpepe.minimarket.dao.UsuarioDao;
import pe.com.donpepe.minimarket.model.RolUsuario;
import pe.com.donpepe.minimarket.model.Usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

public class SecurityService {
    private static final Logger log = LoggerFactory.getLogger(SecurityService.class);
    private static final int MAX_INTENTOS_FALLIDOS = 3;
    private static final int HASH_ITERATIONS = 12000;

    private final UsuarioDao usuarioDao;
    private Usuario usuarioAutenticado;

    public SecurityService(UsuarioDao usuarioDao) {
        this.usuarioDao = Preconditions.checkNotNull(usuarioDao, "UsuarioDao requerido");
    }

    public static String generarSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hashPassword(String plainPassword, String salt) {
        Preconditions.checkArgument(StringUtils.isNotBlank(plainPassword), "La contrasena no puede estar vacia");
        Preconditions.checkArgument(StringUtils.isNotBlank(salt), "Salt obligatorio");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = (salt + ":" + plainPassword).getBytes(StandardCharsets.UTF_8);
            for (int i = 0; i < HASH_ITERATIONS; i++) {
                digest.reset();
                hash = digest.digest(hash);
            }
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Error al cifrar contrasena", e);
        }
    }

    public static String maskDni(String dni) {
        if (StringUtils.isBlank(dni) || dni.length() < 4) return "********";
        return "****" + dni.substring(dni.length() - 4);
    }

    public static String sanitizeInput(String rawInput) {
        if (rawInput == null) return "";
        return StringUtils.trimToEmpty(rawInput).replaceAll("[;'\"\\-\\-]", "");
    }

    public static void validarCodigoEan13(String ean13) {
        Preconditions.checkArgument(
                StringUtils.isNotBlank(ean13) && StringUtils.isNumeric(ean13) && (ean13.length() == 13 || ean13.length() == 8),
                "El codigo de barras debe tener 8 o 13 digitos numericos."
        );
    }

    public static void validarDniPeruano(String dni) {
        Preconditions.checkArgument(
                StringUtils.isNotBlank(dni) && StringUtils.isNumeric(dni) && dni.length() == 8,
                "El DNI debe tener exactamente 8 digitos numericos."
        );
    }

    public Usuario autenticar(String username, String plainPassword) {
        String cleanUser = sanitizeInput(username);
        Preconditions.checkArgument(StringUtils.isNotBlank(cleanUser), "Ingrese su nombre de usuario.");
        Preconditions.checkArgument(StringUtils.isNotBlank(plainPassword), "Ingrese su contrasena.");

        Optional<Usuario> opt = usuarioDao.buscarPorUsername(cleanUser);
        if (opt.isEmpty()) {
            log.warn("Intento de acceso con usuario inexistente: {}", cleanUser);
            throw new SecurityException("Usuario o contrasena incorrectos.");
        }

        Usuario u = opt.get();
        if (u.isBloqueado() || !u.isActivo()) {
            log.error("Acceso denegado: cuenta bloqueada para usuario {}", cleanUser);
            throw new SecurityException("Cuenta bloqueada tras 3 intentos fallidos. Contacte al administrador.");
        }

        String computedHash = hashPassword(plainPassword, u.getSalt());
        if (!computedHash.equals(u.getPasswordHash())) {
            int intentos = u.getIntentosFallidos() + 1;
            u.setIntentosFallidos(intentos);
            if (intentos >= MAX_INTENTOS_FALLIDOS) {
                u.setBloqueado(true);
                log.error("Usuario {} bloqueado tras {} intentos fallidos", cleanUser, intentos);
            } else {
                log.warn("Clave incorrecta para {}. Intento {}/{}", cleanUser, intentos, MAX_INTENTOS_FALLIDOS);
            }
            usuarioDao.actualizar(u);
            throw new SecurityException("Contrasena incorrecta. Intento " + intentos + " de " + MAX_INTENTOS_FALLIDOS + ".");
        }

        u.setIntentosFallidos(0);
        usuarioDao.actualizar(u);
        this.usuarioAutenticado = u;
        log.info("Sesion iniciada: usuario={} rol={}", u.getUsername(), u.getRol());
        return u;
    }

    public void cerrarSesion() {
        if (this.usuarioAutenticado != null) {
            log.info("Sesion cerrada: usuario={}", this.usuarioAutenticado.getUsername());
            this.usuarioAutenticado = null;
        }
    }

    public boolean tienePermiso(Usuario usuario, RolUsuario... rolesPermitidos) {
        Preconditions.checkNotNull(usuario, "No hay sesion activa");
        for (RolUsuario r : rolesPermitidos) if (usuario.getRol() == r) return true;
        return false;
    }

    public Usuario getUsuarioAutenticado() { return usuarioAutenticado; }
}
