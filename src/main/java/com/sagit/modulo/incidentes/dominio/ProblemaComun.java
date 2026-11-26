package com.sagit.modulo.incidentes.dominio;

/** Catálogo de problemas frecuentes que el usuario marca en el formulario rápido. */
public enum ProblemaComun {
    SIN_INTERNET("No tengo conexión a internet o a la red", "Red", Severidad.MEDIA),
    OLVIDE_CONTRASENA("Olvidé mi contraseña o mi cuenta está bloqueada", "Accesos", Severidad.BAJA),
    IMPRESORA("La impresora no imprime", "Periféricos", Severidad.BAJA),
    EQUIPO_LENTO("Mi computadora está muy lenta", "Equipo", Severidad.BAJA),
    CORREO("No puedo enviar o recibir correos", "Correo", Severidad.MEDIA),
    SISTEMA_NO_ABRE("Un sistema o aplicación no abre", "Aplicaciones", Severidad.MEDIA),
    VPN("No puedo conectarme a la VPN", "Red", Severidad.MEDIA),
    VIRUS("Sospecho de un virus o un correo malicioso", "Seguridad", Severidad.ALTA);

    private final String descripcion;
    private final String categoria;
    private final Severidad severidadBase;

    ProblemaComun(String descripcion, String categoria, Severidad severidadBase) {
        this.descripcion = descripcion;
        this.categoria = categoria;
        this.severidadBase = severidadBase;
    }

    public String descripcion() {
        return descripcion;
    }

    public String categoria() {
        return categoria;
    }

    public Severidad severidadBase() {
        return severidadBase;
    }
}
