package com.pilote.securite;

import com.pilote.compte.enums.RoleGlobal;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.model.Utilisateur;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Adaptateur Spring Security d'un compte PILOTE (Utilisateur).
 *
 * <p>Il expose les données nécessaires au filtre JWT et aux @PreAuthorize :
 * le username, le hash BCrypt pour la vérification du mot de passe, le rôle
 * global transformé en autorité {@code ROLE_DIRECTION}, {@code ROLE_COLLABORATEUR}
 * ou {@code ROLE_CLIENT}, et l'état actif.</p>
 *
 * <p>Point clé du cahier des charges : les jetons JWT ne portent pas les droits
 * définitifs. À chaque requête, AuthTokenFilter recharge ce UserDetails depuis
 * la base : si le compte a été désactivé entre-temps, {@link #isEnabled()} vaut
 * false et la requête est refusée même si le jeton n'est pas encore expiré.</p>
 */
public class UserDetailsImpl implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String username;
    private final String motDePasseHache;
    private final String nom;
    private final String prenom;
    private final RoleGlobal roleGlobal;
    private final boolean actif;
    private final boolean mustChangePassword;
    private final String matricule;

    private UserDetailsImpl(Long id, String username, String motDePasseHache,
                            String nom, String prenom, RoleGlobal roleGlobal,
                            boolean actif, boolean mustChangePassword, String matricule) {
        this.id = id;
        this.username = username;
        this.motDePasseHache = motDePasseHache;
        this.nom = nom;
        this.prenom = prenom;
        this.roleGlobal = roleGlobal;
        this.actif = actif;
        this.mustChangePassword = mustChangePassword;
        this.matricule = matricule;
    }

    /**
     * Construit l'adaptateur à partir d'une entité Utilisateur chargée de la base.
     * Le matricule n'existe que pour les collaborateurs (dont la direction).
     */
    public static UserDetailsImpl construire(Utilisateur utilisateur) {
        String matricule = utilisateur instanceof Collaborateur c ? c.getMatricule() : null;
        return new UserDetailsImpl(
                utilisateur.getId(),
                utilisateur.getUsername(),
                utilisateur.getMotDePasseHache(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getRoleGlobal(),
                utilisateur.isActif(),
                utilisateur.isMustChangePassword(),
                matricule
        );
    }

    /**
     * Autorités Spring Security : le rôle global devient ROLE_DIRECTION,
     * ROLE_COLLABORATEUR ou ROLE_CLIENT (utilisé par hasRole('DIRECTION')).
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + roleGlobal.name()));
    }

    @Override
    public String getPassword() {
        return motDePasseHache;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /** RG21 : un compte désactivé n'est plus considéré comme utilisable. */
    @Override
    public boolean isEnabled() {
        return actif;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public RoleGlobal getRoleGlobal() {
        return roleGlobal;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public String getMatricule() {
        return matricule;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }
}
