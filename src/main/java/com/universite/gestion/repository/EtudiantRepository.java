package com.universite.gestion.repository;

import com.universite.gestion.model.Etudiant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EtudiantRepository extends JpaRepository<Etudiant, Long> {
    boolean existsByEmail(String email);
    Optional<Etudiant> findByEmail(String email);
}
