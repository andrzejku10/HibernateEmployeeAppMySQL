package com.example.hibernateemployeeappmysql.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grupy_pracownicze")
public class GrupaPracownicza {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nazwa;

    @OneToMany(mappedBy = "grupaPracownicza", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Pracownik> pracownicy = new ArrayList<>();

    @OneToMany(mappedBy = "grupa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Rate> oceny = new ArrayList<>();

    public GrupaPracownicza() {
    }

    public GrupaPracownicza(String nazwa) {
        this.nazwa = nazwa;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNazwa() {
        return nazwa;
    }

    public void setNazwa(String nazwa) {
        this.nazwa = nazwa;
    }

    public List<Pracownik> getPracownicy() {
        return pracownicy;
    }

    public void setPracownicy(List<Pracownik> pracownicy) {
        this.pracownicy = pracownicy;
    }

    public List<Rate> getOceny() {
        return oceny;
    }

    public void setOceny(List<Rate> oceny) {
        this.oceny = oceny;
    }

    public void dodajPracownika(Pracownik p) {
        this.pracownicy.add(p);
        p.setGrupaPracownicza(this);
    }

    public void usunPracownika(Pracownik p) {
        this.pracownicy.remove(p);
        p.setGrupaPracownicza(null);
    }

    public void dodajOcene(Rate rate) {
        this.oceny.add(rate);
        rate.setGrupa(this);
    }

    public void usunOcene(Rate rate) {
        this.oceny.remove(rate);
        rate.setGrupa(null);
    }

    @Override
    public String toString() {
        return nazwa;
    }
}
