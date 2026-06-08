package com.clinic.repository;

import com.clinic.model.Provider; // Replace with your actual Provider model package

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProviderRepository extends JpaRepository<Provider, Long> {
	Optional<Provider> findByFirstNameAndLastName(String firstName, String lastName);
	List<Provider> findByFirstName(String firstName);
}