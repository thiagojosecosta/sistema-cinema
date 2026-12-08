package com.mycompany.cinemasistema.modelo;

public class Sala {

    private int id;
    private int numero;
    private String tipo;
    private int fileiras;
    private int poltronasPorFileira;

    public Sala() {
    }

    public Sala(int numero, String tipo, int fileiras, int poltronasPorFileira) {
        this.numero = numero;
        this.tipo = tipo;
        this.fileiras = fileiras;
        this.poltronasPorFileira = poltronasPorFileira;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public int getFileiras() {
        return fileiras;
    }

    public void setFileiras(int fileiras) {
        this.fileiras = fileiras;
    }

    public int getPoltronasPorFileira() {
        return poltronasPorFileira;
    }

    public void setPoltronasPorFileira(int poltronasPorFileira) {
        this.poltronasPorFileira = poltronasPorFileira;
    }

    public int getCapacidade() {
        return fileiras * poltronasPorFileira;
    }

    /** A poltrona (ex.: "C7") existe nesta sala? Fileiras de A em diante. */
    public boolean temPoltrona(String poltrona) {
        if (poltrona == null || !poltrona.matches("[A-Z][1-9][0-9]?")) {
            return false;
        }
        int fileira = poltrona.charAt(0) - 'A' + 1;
        int numero = Integer.parseInt(poltrona.substring(1));
        return fileira <= fileiras && numero <= poltronasPorFileira;
    }

    @Override
    public String toString() {
        return "Sala " + numero + " - " + tipo;
    }
}
