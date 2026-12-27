package tn.esprit.backend.service.impl;

/** Essai : code mauvais et non teste, pour verifier que le Quality Gate arrete le pipeline. */
public class CodeVolontairementMauvais {

    public int longueur(String texte) {
        String copie = null;
        if (texte == texte) {
            return copie.length();
        }
        return 0;
    }

    public double moyenne(int total) {
        int nombre = 0;
        return total / nombre;
    }

    public boolean memeNom(String premier, String second) {
        return premier == second;
    }
}
