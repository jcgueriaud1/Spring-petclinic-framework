package org.springframework.samples.petclinic.owner;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Repository class for {@link Owner} domain objects.
 */
public interface OwnerRepository extends Repository<Owner, Integer> {

    /**
     * Retrieve all {@link PetType}s from the data store.
     */
    @Query("SELECT ptype FROM PetType ptype ORDER BY ptype.name")
    @Transactional(readOnly = true)
    List<PetType> findPetTypes();

    /**
     * Retrieve {@link Owner}s from the data store by last name, returning all owners whose last name
     * <i>starts</i> with the given name.
     */
    @Query("SELECT DISTINCT owner FROM Owner owner WHERE LOWER(owner.lastName) LIKE LOWER(CONCAT(:lastName, '%')) ORDER BY owner.lastName, owner.firstName")
    @Transactional(readOnly = true)
    List<Owner> findByLastName(@Param("lastName") String lastName);

    @Transactional(readOnly = true)
    Optional<Owner> findById(Integer id);

    Owner save(Owner owner);

    @Transactional(readOnly = true)
    long count();
}
