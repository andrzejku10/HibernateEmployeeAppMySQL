package com.example.hibernateemployeeappmysql.dao;

import com.example.hibernateemployeeappmysql.model.GrupaPracownicza;
import com.example.hibernateemployeeappmysql.model.Pracownik;


import java.util.List;

public class PracownikDao extends AbstractDao<Pracownik> {

    public PracownikDao() {
        super(Pracownik.class);
    }

    public List<Pracownik> findByLastNameContaining(String lastNameFragment) {
        return executeWithResult(em ->
                em.createQuery("SELECT p FROM Pracownik p WHERE LOWER(p.nazwisko) LIKE LOWER(:name)", Pracownik.class)
                        .setParameter("name", "%" + lastNameFragment + "%")
                        .getResultList()
        );
    }

    public List<Pracownik> findByGroup(GrupaPracownicza grupa) {
        if (grupa == null || grupa.getId() == null) {
            return List.of();
        }
        return executeWithResult(em ->
                em.createQuery("SELECT p FROM Pracownik p WHERE p.grupaPracownicza.id = :groupId", Pracownik.class)
                        .setParameter("groupId", grupa.getId())
                        .getResultList()
        );
    }
}
