package com.clinic.repository;

import com.clinic.model.ClinicalNote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ClinicalNoteRepository extends JpaRepository<ClinicalNote, Long> {

	Optional<ClinicalNote> findByEncounterId(Long encounterId);
}
