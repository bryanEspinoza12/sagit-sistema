package com.sagit.modulo.usuarios.dominio;

/** Roles del SA-GIT (stakeholders del informe de la Unidad II) y sus permisos. */
public enum Rol {
    ADMINISTRADOR_TI("Administrador de TI"),
    SOPORTE_TI("Personal de Soporte TI"),
    USUARIO_FINAL("Usuario Final"),
    MONITOREO("Sistema de Monitoreo");

    private final String nombre;

    Rol(String nombre) {
        this.nombre = nombre;
    }

    public String nombre() {
        return nombre;
    }

    /** Puede ver todos los incidentes, el historial y las métricas (RF07). */
    public boolean esPersonalTi() {
        return this == ADMINISTRADOR_TI || this == SOPORTE_TI;
    }

    /** Puede aprobar o rechazar acciones correctivas críticas (RF05, RNF06). */
    public boolean puedeAprobar() {
        return this == ADMINISTRADOR_TI;
    }

    /** Puede administrar cuentas de usuario. */
    public boolean puedeGestionarUsuarios() {
        return this == ADMINISTRADOR_TI;
    }

    /** Puede iniciar sesión en la interfaz gráfica (MONITOREO solo usa la API). */
    public boolean usaInterfaz() {
        return this != MONITOREO;
    }
}
