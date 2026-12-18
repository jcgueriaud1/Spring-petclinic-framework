package org.springframework.samples.petclinic.vet;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Repository class for {@link Vet} domain objects, in plain SQL ({@link JdbcClient}).
 */
@Repository
public class VetRepository {

    private final JdbcClient jdbc;

    public VetRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Retrieve all {@link Vet}s from the data store, with their specialties.
     */
    @Cacheable("vets")
    public Collection<Vet> findAll() {
        Map<Integer, Vet> vets = new LinkedHashMap<>();
        jdbc.sql("SELECT id, first_name, last_name FROM vets ORDER BY id").query(rs -> {
            Vet vet = new Vet();
            vet.setId(rs.getInt("id"));
            vet.setFirstName(rs.getString("first_name"));
            vet.setLastName(rs.getString("last_name"));
            vets.put(vet.getId(), vet);
        });
        jdbc.sql("""
                SELECT vs.vet_id, s.id, s.name FROM vet_specialties vs
                JOIN specialties s ON s.id = vs.specialty_id""").query(rs -> {
            Specialty specialty = new Specialty();
            specialty.setId(rs.getInt("id"));
            specialty.setName(rs.getString("name"));
            vets.get(rs.getInt("vet_id")).addSpecialty(specialty);
        });
        return vets.values();
    }
}
