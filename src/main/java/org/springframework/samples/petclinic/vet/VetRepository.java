package org.springframework.samples.petclinic.vet;

import java.util.Collection;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Repository class for {@link Vet} domain objects.
 */
public interface VetRepository extends Repository<Vet, Integer> {

    /**
     * Retrieve all {@link Vet}s from the data store.
     */
    @Transactional(readOnly = true)
    @Cacheable("vets")
    Collection<Vet> findAll();
}
