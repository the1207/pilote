package com.pilote.compte.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Génère un mot de passe provisoire aléatoire respectant la politique imposée :
 * au moins 10 caractères, une majuscule et un chiffre.
 *
 * <p>Utilisé lors de la création d'un collaborateur ou d'un contact client.
 * Le mot de passe est ensuite haché en BCrypt avant stockage et n'est jamais
 * conservé en clair (transmis par courriel ou affiché en console en développement).</p>
 */
@Component
public class GenerateurMotDePasse {

    private static final String MAJUSCULES = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String MINUSCULES = "abcdefghijkmnopqrstuvwxyz";
    private static final String CHIFFRES = "23456789";
    private static final String SPECIAUX = "!@#$%*?";
    private static final int LONGUEUR = 14;

    // SecureRandom (et non Random) : générateur cryptographiquement sûr.
    private final SecureRandom aleatoire = new SecureRandom();

    public String generer() {
        List<Character> caracteres = new ArrayList<>(LONGUEUR);

        // Garantit la présence d'au moins une majuscule, une minuscule, un chiffre et un spécial.
        caracteres.add(choisir(MAJUSCULES));
        caracteres.add(choisir(MINUSCULES));
        caracteres.add(choisir(CHIFFRES));
        caracteres.add(choisir(SPECIAUX));

        // Complète avec des caractères tirés dans l'ensemble complet.
        String tous = MAJUSCULES + MINUSCULES + CHIFFRES + SPECIAUX;
        while (caracteres.size() < LONGUEUR) {
            caracteres.add(choisir(tous));
        }

        // Mélange pour que la position des caractères obligatoires soit aléatoire.
        Collections.shuffle(caracteres, aleatoire);

        StringBuilder resultat = new StringBuilder(LONGUEUR);
        for (char c : caracteres) {
            resultat.append(c);
        }
        return resultat.toString();
    }

    private char choisir(String alphabet) {
        return alphabet.charAt(aleatoire.nextInt(alphabet.length()));
    }
}
