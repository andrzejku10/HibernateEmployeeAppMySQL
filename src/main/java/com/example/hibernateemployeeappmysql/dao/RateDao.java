package com.example.hibernateemployeeappmysql.dao;

import com.example.hibernateemployeeappmysql.model.GrupaPracownicza;
import com.example.hibernateemployeeappmysql.model.Rate;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import java.util.List;

public class RateDao extends AbstractDao<Rate> {

    public RateDao() {
        super(Rate.class);
    }

    public List<Rate> findByGroup(GrupaPracownicza grupa) {
        if (grupa == null || grupa.getId() == null) {
            return List.of();
        }
        return executeWithResult(em ->
                em.createQuery("SELECT r FROM Rate r WHERE r.grupa.id = :groupId ORDER BY r.dataWystawienia DESC", Rate.class)
                        .setParameter("groupId", grupa.getId())
                        .getResultList()
        );
    }

    public List<Object[]> getRateStatsByGroup() {
        return executeWithResult(em ->
                em.createQuery("SELECT r.grupa.nazwa, COUNT(r), AVG(r.wartoscOceny) FROM Rate r GROUP BY r.grupa.nazwa", Object[].class)
                        .getResultList()
        );
    }

    public List<Rate> findRatesWithCommentForGroup(GrupaPracownicza grupa) {
        if (grupa == null || grupa.getId() == null) {
            return List.of();
        }
        return executeWithResult(em -> {
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Rate> cq = cb.createQuery(Rate.class);
            Root<Rate> rateRoot = cq.from(Rate.class);

            cq.select(rateRoot)
                    .where(
                            cb.and(
                                    cb.equal(rateRoot.get("grupa"), grupa),
                                    cb.isNotNull(rateRoot.get("komentarz"))
                            )
                    );
            return em.createQuery(cq).getResultList();
        });
    }
}
