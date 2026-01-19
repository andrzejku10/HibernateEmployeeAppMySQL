package com.example.hibernateemployeeappmysql.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDate;

@Entity
@Table(name = "oceny")
public class Rate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wartosc_oceny", nullable = false)
    private int wartoscOceny;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "grupa_id", nullable = false)
    private GrupaPracownicza grupa;

    @Column(name = "data_wystawienia", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDate dataWystawienia;

    @Column(columnDefinition = "TEXT")
    private String komentarz;

    public Rate() {
    }

    public Rate(int wartoscOceny, GrupaPracownicza grupa, String komentarz) {
        if (wartoscOceny < 0 || wartoscOceny > 6) {
            throw new IllegalArgumentException("Wartość oceny musi być w skali 0-6.");
        }
        this.wartoscOceny = wartoscOceny;
        this.grupa = grupa;
        this.komentarz = komentarz;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public int getWartoscOceny() { return wartoscOceny; }
    public void setWartoscOceny(int wartoscOceny) {
        if (wartoscOceny < 0 || wartoscOceny > 6) {
            throw new IllegalArgumentException("Wartość oceny musi być w skali 0-6.");
        }
        this.wartoscOceny = wartoscOceny;
    }
    public GrupaPracownicza getGrupa() { return grupa; }
    public void setGrupa(GrupaPracownicza grupa) { this.grupa = grupa; }
    public LocalDate getDataWystawienia() { return dataWystawienia; }
    public void setDataWystawienia(LocalDate dataWystawienia) { this.dataWystawienia = dataWystawienia; }
    public String getKomentarz() { return komentarz; }
    public void setKomentarz(String komentarz) { this.komentarz = komentarz; }

    @Override
    public String toString() {
        return "Ocena: " + wartoscOceny + "/6 dla " + (grupa != null ? grupa.getNazwa() : "BRAK GRUPY") + " z dnia " + dataWystawienia;
    }
}
