package com.sagit.modulo.ia.adaptador.salida.conocimiento;

import com.sagit.modulo.incidentes.dominio.AccionCorrectiva.NivelRiesgo;
import com.sagit.modulo.ia.puerto.salida.BaseConocimiento.Coincidencia;

import com.sagit.modulo.ia.dominio.ArticuloConocimiento;
import com.sagit.modulo.ia.puerto.salida.BaseConocimiento;
import com.sagit.modulo.incidentes.dominio.MotorClasificacion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Base de conocimiento local con recuperación por similitud (TF-IDF + coseno), que simula la búsqueda
 * vectorial de Qdrant del diseño original. La similitud se calibra con raíz cuadrada (0 a 1).
 */
public class BaseConocimientoLocal implements BaseConocimiento {

    private static final Set<String> VACIAS = Set.of("de", "la", "el", "en", "y", "a", "que", "los", "las", "un",
            "una", "por", "con", "no", "se", "del", "al", "mi", "me", "es", "lo", "para", "su", "o", "muy", "esta",
            "este", "ya", "hay", "desde", "the", "of", "and", "to", "is", "tengo", "puedo", "pero", "como");

    private final List<ArticuloConocimiento> articulos = new ArrayList<>();
    private final List<Map<String, Double>> vectores = new ArrayList<>();
    private final Map<String, Double> idf = new HashMap<>();

    public BaseConocimientoLocal(List<ArticuloConocimiento> articulos) {
        this.articulos.addAll(articulos);
        indexar();
    }

    /** Carga los artículos desde el recurso conocimiento.txt del classpath. */
    public static BaseConocimientoLocal desdeRecurso(String recurso) {
        List<ArticuloConocimiento> lista = new ArrayList<>();
        try (InputStream in = BaseConocimientoLocal.class.getResourceAsStream(recurso)) {
            if (in == null) {
                throw new IllegalStateException("No se encontró la base de conocimiento " + recurso);
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String linea;
            while ((linea = r.readLine()) != null) {
                if (linea.isBlank() || linea.startsWith("#")) continue;
                String[] p = linea.split("\\|", -1);
                if (p.length != 8) continue;
                lista.add(new ArticuloConocimiento(p[0].strip(), p[1].strip(), p[2].strip(), p[3].strip(),
                        p[4].strip(), p[5].strip(), p[6].strip(), NivelRiesgo.valueOf(p[7].strip())));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la base de conocimiento", e);
        }
        return new BaseConocimientoLocal(lista);
    }

    public List<ArticuloConocimiento> articulos() {
        return List.copyOf(articulos);
    }

    private void indexar() {
        List<Map<String, Integer>> frecuencias = new ArrayList<>();
        Map<String, Integer> documentos = new HashMap<>();
        for (ArticuloConocimiento a : articulos) {
            String texto = a.titulo() + " " + a.palabrasClave() + " " + a.palabrasClave() + " " + a.categoria() + " " + a.causa();
            Map<String, Integer> tf = contar(texto);
            frecuencias.add(tf);
            tf.keySet().forEach(t -> documentos.merge(t, 1, Integer::sum));
        }
        int n = Math.max(1, articulos.size());
        documentos.forEach((t, df) -> idf.put(t, Math.log(1.0 + (double) n / df)));
        for (Map<String, Integer> tf : frecuencias) {
            vectores.add(ponderar(tf));
        }
    }

    @Override
    public List<Coincidencia> buscar(String texto, int maximo) {
        Map<String, Double> consulta = ponderar(contar(texto));
        if (consulta.isEmpty()) {
            return List.of();
        }
        List<Coincidencia> resultado = new ArrayList<>();
        for (int i = 0; i < articulos.size(); i++) {
            Map<String, Double> doc = vectores.get(i);
            double coseno = coseno(consulta, doc);
            if (coseno > 0) {
                // Penaliza coincidencias de un solo término: una palabra suelta no basta para un diagnóstico confiable
                long comunes = consulta.keySet().stream().filter(doc::containsKey).count();
                double cobertura = Math.min(1.0, comunes / 2.0);
                resultado.add(new Coincidencia(articulos.get(i), Math.min(1.0, Math.sqrt(coseno) * cobertura)));
            }
        }
        resultado.sort(Comparator.comparingDouble(Coincidencia::similitud).reversed());
        return resultado.subList(0, Math.min(maximo, resultado.size()));
    }

    private Map<String, Integer> contar(String texto) {
        Map<String, Integer> tf = new HashMap<>();
        for (String palabra : MotorClasificacion.normalizar(texto).split("[^a-z0-9%]+")) {
            if (palabra.length() < 2 || VACIAS.contains(palabra)) continue;
            tf.merge(raiz(palabra), 1, Integer::sum);
        }
        return tf;
    }

    /** Lematización simple: recorta terminaciones para unir "lento", "lenta", "lentitud". */
    private static String raiz(String palabra) {
        return palabra.length() > 5 ? palabra.substring(0, 5) : palabra;
    }

    private Map<String, Double> ponderar(Map<String, Integer> tf) {
        Map<String, Double> v = new HashMap<>();
        tf.forEach((t, f) -> {
            Double peso = idf.get(t);
            if (peso != null) v.put(t, (1 + Math.log(f)) * peso);
        });
        return v;
    }

    private static double coseno(Map<String, Double> a, Map<String, Double> b) {
        double prod = 0;
        for (Map.Entry<String, Double> e : a.entrySet()) {
            Double o = b.get(e.getKey());
            if (o != null) prod += e.getValue() * o;
        }
        double na = Math.sqrt(a.values().stream().mapToDouble(x -> x * x).sum());
        double nb = Math.sqrt(b.values().stream().mapToDouble(x -> x * x).sum());
        return na == 0 || nb == 0 ? 0 : prod / (na * nb);
    }
}
