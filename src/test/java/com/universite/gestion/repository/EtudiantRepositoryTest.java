package com.universite.gestion.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.universite.gestion.model.Etudiant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@ActiveProfiles("test")
class EtudiantRepositoryTest {

    @Autowired
    private EtudiantRepository repository;

    @Test
    void enregistrerUnEtudiantLuiAttribueUnIdentifiant() {
        Etudiant etudiant = repository.save(new Etudiant("Sara Alaoui", "sara@univ.ma"));
        assertNotNull(etudiant.getId());
        assertEquals(1, repository.count());
    }

    @Test
    void deuxEtudiantsNePeuventPasAvoirLeMemeEmail() {
        repository.saveAndFlush(new Etudiant("Sara Alaoui", "sara@univ.ma"));
        assertThrows(DataIntegrityViolationException.class,
            () -> repository.saveAndFlush(new Etudiant("Autre Nom", "sara@univ.ma")));
    }

    // Exercice demandé : vérifier la suppression
    @Test
    void supprimerUnEtudiantLeRetireDeFindAll() {
        Etudiant e = repository.save(new Etudiant("Karim", "karim@univ.ma"));
        repository.deleteById(e.getId());
        assertFalse(repository.findAll().stream().anyMatch(x -> x.getId().equals(e.getId())));
    }
}
