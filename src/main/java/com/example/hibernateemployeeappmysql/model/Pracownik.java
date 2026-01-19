package com.example.hibernateemployeeappmysql.model;

import jakarta.persistence.*;

@Entity
@Table(name = "pracownicy")
public class Pracownik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String imie;

    @Column(nullable = false)
    private String nazwisko;

    private double wynagrodzenie;

    @Enumerated(EnumType.STRING)
    @Column(name = "stan_pracownika", nullable = false)
    private StanPracownika stan;

    private String choroba;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "grupa_id")
    private GrupaPracownicza grupaPracownicza;

    public enum StanPracownika {
        OBECNY("Obecny"),
        NIEOBECNY("Nieobecny"),
        CHORY("Chory"),
        DELEGACJA("Delegacja");

        private final String displayName;
        StanPracownika(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
        @Override public String toString() { return displayName; }
    }

    public Pracownik() {
    }

    public Pracownik(String imie, String nazwisko, double wynagrodzenie, StanPracownika stan, String choroba) {
        this.imie = imie;
        this.nazwisko = nazwisko;
        this.wynagrodzenie = wynagrodzenie;
        this.stan = stan;
        if (stan != StanPracownika.CHORY) {
            this.choroba = null;
        } else {
            this.choroba = choroba;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getImie() { return imie; }
    public void setImie(String imie) { this.imie = imie; }
    public String getNazwisko() { return nazwisko; }
    public void setNazwisko(String nazwisko) { this.nazwisko = nazwisko; }
    public double getWynagrodzenie() { return wynagrodzenie; }
    public void setWynagrodzenie(double wynagrodzenie) { this.wynagrodzenie = wynagrodzenie; }
    public StanPracownika getStan() { return stan; }
    public void setStan(StanPracownika stan) {
        this.stan = stan;
        if (this.stan != StanPracownika.CHORY) {
            this.choroba = null;
        }
    }
    public String getChoroba() { return choroba; }
    public void setChoroba(String choroba) { this.choroba = choroba; }
    public GrupaPracownicza getGrupaPracownicza() { return grupaPracownicza; }
    public void setGrupaPracownicza(GrupaPracownicza grupaPracownicza) { this.grupaPracownicza = grupaPracownicza; }

    @Override
    public String toString() {
        return imie + " " + nazwisko;
    }
}
