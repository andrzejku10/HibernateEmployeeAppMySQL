package com.example.hibernateemployeeappmysql.dao;

import com.example.hibernateemployeeappmysql.util.HibernateUtil; // Poprawiony import
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public abstract class AbstractDao<T> {
    private Class<T> clazz;

    protected AbstractDao(Class<T> clazz) {
        this.clazz = clazz;
    }

    protected void executeInsideTransaction(Consumer<EntityManager> action) {
        EntityManager em = HibernateUtil.getEntityManagerFactory().createEntityManager();
        EntityTransaction tx = null;
        try {
            tx = em.getTransaction();
            tx.begin();
            action.accept(em);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx != null && tx.isActive()) tx.rollback();
            System.err.println("Transaction failed: " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            em.close();
        }
    }

    protected <R> R executeWithResult(Function<EntityManager, R> action) {
        EntityManager em = HibernateUtil.getEntityManagerFactory().createEntityManager();
        try {
            return action.apply(em);
        } catch (RuntimeException e) {
            System.err.println("Query execution failed: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
        finally {
            em.close();
        }
    }

    public Optional<T> findById(Long id) {
        return executeWithResult(em -> Optional.ofNullable(em.find(clazz, id)));
    }

    public List<T> findAll() {
        return executeWithResult(em -> em.createQuery("FROM " + clazz.getName(), clazz).getResultList());
    }

    public void save(T entity) {
        executeInsideTransaction(em -> em.persist(entity));
    }

    public T update(T entity) {
        final T[] updatedEntity = (T[]) new Object[1];
        executeInsideTransaction(em -> updatedEntity[0] = em.merge(entity));
        return updatedEntity[0];
    }

    public void delete(T entity) {
        executeInsideTransaction(em -> em.remove(em.contains(entity) ? entity : em.merge(entity)));
    }

    public void deleteById(Long id) {
        findById(id).ifPresent(this::delete);
    }
}
