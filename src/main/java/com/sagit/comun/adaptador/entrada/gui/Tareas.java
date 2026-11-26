package com.sagit.comun.adaptador.entrada.gui;

import com.sagit.comun.dominio.DatosInvalidosException;
import com.sagit.comun.dominio.SagitException;
import com.sagit.modulo.usuarios.dominio.AccesoDenegadoException;

import java.awt.Component;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/** Ejecuta las llamadas al núcleo fuera del hilo de la interfaz y muestra los errores de forma amigable. */
public final class Tareas {

    private Tareas() {
    }

    public static <T> void ejecutar(Component padre, Supplier<T> tarea, Consumer<T> alTerminar) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return tarea.get();
            }

            @Override
            protected void done() {
                try {
                    alTerminar.accept(get());
                } catch (ExecutionException e) {
                    mostrarError(padre, e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /** Para refrescos automáticos: los errores se registran en el log sin interrumpir al usuario. */
    public static <T> void refrescar(Supplier<T> tarea, Consumer<T> alTerminar) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return tarea.get();
            }

            @Override
            protected void done() {
                try {
                    alTerminar.accept(get());
                } catch (ExecutionException e) {
                    java.util.logging.Logger.getLogger(Tareas.class.getName())
                            .fine(() -> "Refresco fallido: " + e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    public static void mostrarError(Component padre, Throwable e) {
        String titulo;
        int tipo = JOptionPane.WARNING_MESSAGE;
        if (e instanceof DatosInvalidosException) {
            titulo = "Revise los datos";
        } else if (e instanceof AccesoDenegadoException) {
            titulo = "Acceso denegado";
        } else if (e instanceof SagitException) {
            titulo = "Operación no permitida";
        } else if (e != null && e.getClass().getSimpleName().equals("RepositorioNoDisponibleException")) {
            titulo = "Almacenamiento no disponible";
            tipo = JOptionPane.ERROR_MESSAGE;
        } else {
            titulo = "Error inesperado";
            tipo = JOptionPane.ERROR_MESSAGE;
        }
        String msg = e == null ? "Error desconocido" : (e.getMessage() == null ? e.toString() : e.getMessage());
        JOptionPane.showMessageDialog(padre, msg, titulo, tipo);
    }
}
