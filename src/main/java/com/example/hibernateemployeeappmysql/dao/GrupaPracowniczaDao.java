package com.example.hibernateemployeeappmysql.dao;

import com.example.hibernateemployeeappmysql.model.GrupaPracownicza;
import com.example.hibernateemployeeappmysql.model.Pracownik;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class GrupaPracowniczaDao extends AbstractDao<GrupaPracownicza> {

    public GrupaPracowniczaDao() {
        super(GrupaPracownicza.class);
    }

    public Optional<GrupaPracownicza> findByName(String name) {
        return executeWithResult(em -> {
            try {
                return Optional.ofNullable(em.createQuery("SELECT g FROM GrupaPracownicza g WHERE g.nazwa = :name", GrupaPracownicza.class)
                        .setParameter("name", name)
                        .getSingleResult());
            } catch (NoResultException e) {
                return Optional.empty();
            }
        });
    }

    public List<Pracownik> getPracownicy(Long grupaId) {
        return executeWithResult(em -> {
            GrupaPracownicza grupa = em.find(GrupaPracownicza.class, grupaId);
            if (grupa != null) {
                // Dostęp do listy pracowników wewnątrz sesji (dzięki FetchType.EAGER lub inicjalizacji)
                return new ArrayList<>(grupa.getPracownicy()); // Zwróć kopię, aby uniknąć problemów z detached entities
            }
            return Collections.emptyList();
        });
    }

    public Optional<GrupaPracownicza> refresh(GrupaPracownicza grupa) {
        if (grupa == null || grupa.getId() == null) {
            return Optional.empty();
        }
        return executeWithResult(em -> {
            GrupaPracownicza refreshedGrupa = em.find(GrupaPracownicza.class, grupa.getId());
            if (refreshedGrupa != null) {
                em.refresh(refreshedGrupa);
            }
            return Optional.ofNullable(refreshedGrupa);
        });
    }
}
