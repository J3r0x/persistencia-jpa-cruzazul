package ec.ups.cruzazul.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * CRUD genérico sobre cualquier entidad del modelo. Cada operación que escribe
 * (crear, actualizar, eliminar) se ejecuta dentro de su propia transacción.
 *
 * @param <T> clase de la entidad, por ejemplo Producto o Cliente
 */
public class RepositorioJpa<T> {

    private final EntityManager em;
    private final Class<T> tipo;

    public RepositorioJpa(EntityManager em, Class<T> tipo) {
        this.em = em;
        this.tipo = tipo;
    }

    /** CREATE: persist() convierte el objeto en una entidad administrada y genera el INSERT al hacer commit. */
    public T crear(T entidad) {
        return enTransaccion(() -> {
            em.persist(entidad);
            return entidad;
        });
    }

    /** READ por clave primaria: find() devuelve null si no existe. */
    public Optional<T> buscar(Long id) {
        return Optional.ofNullable(em.find(tipo, id));
    }

    /** READ de todos los registros con una consulta JPQL ordenada por id. */
    public List<T> listar() {
        return em.createQuery("SELECT e FROM " + tipo.getSimpleName() + " e ORDER BY e.id", tipo)
                .getResultList();
    }

    /** UPDATE: merge() copia los cambios al contexto de persistencia; el commit genera el UPDATE. */
    public T actualizar(T entidad) {
        return enTransaccion(() -> em.merge(entidad));
    }

    /** DELETE: remove() solo acepta entidades administradas, por eso primero se busca con find(). */
    public boolean eliminar(Long id) {
        T entidad = em.find(tipo, id);
        if (entidad == null) {
            return false;
        }
        enTransaccion(() -> {
            em.remove(entidad);
            return null;
        });
        return true;
    }

    private <R> R enTransaccion(Supplier<R> operacion) {
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            R resultado = operacion.get();
            tx.commit();
            return resultado;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            em.clear();   // tras un error se descarta el contexto para no dejar entidades a medio borrar
            throw e;
        }
    }
}
