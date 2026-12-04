package com.gestioncomercial.gestion_comercial.compartido;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

// una "página" de resultados: los elementos de ESTA página + los datos para navegar.
// Es NUESTRO tipo (no el Page de Spring) para que el núcleo no dependa de Spring.
// Está en compartido/ porque la usan contacto y oportunidad (empresa-service tiene la suya:
// los microservicios no comparten código)
public record Pagina<T>(
        List<T> contenido, // los elementos de esta página
        int pagina, // número de página (empieza en 0)
        int tamano, // cuántos elementos caben en cada página
        long totalElementos, // cuántos hay EN TOTAL en la base de datos
        int totalPaginas) { // cuántas páginas salen en total

    public static final int TAMANO_MAXIMO = 100;

    // convierte el contenido sin perder los datos de la paginación.
    // Ejemplo: Pagina<Contacto> → Pagina<ContactoResponse>
    public <R> Pagina<R> map(Function<T, R> conversor) {
        return conContenido(contenido.stream().map(conversor).toList());
    }

    // la misma página con OTRO contenido (cuando se convierte toda la lista de golpe)
    public <R> Pagina<R> conContenido(List<R> nuevoContenido) {
        return new Pagina<>(nuevoContenido, pagina, tamano, totalElementos, totalPaginas);
    }

    // reglas de la paginación (las usan los dos servicios): 400 si algo no cuadra
    public static void validar(int pagina, int tamano, String ordenarPor, Set<String> camposOrdenables) {
        if (pagina < 0) {
            throw new IllegalArgumentException("La página no puede ser negativa");
        }
        if (tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new IllegalArgumentException("El tamaño debe estar entre 1 y " + TAMANO_MAXIMO);
        }
        if (!camposOrdenables.contains(ordenarPor)) {
            throw new IllegalArgumentException("No se puede ordenar por '" + ordenarPor
                    + "'. Campos válidos: " + camposOrdenables);
        }
    }
}
