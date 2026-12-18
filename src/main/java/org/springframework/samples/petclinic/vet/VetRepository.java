package org.springframework.samples.petclinic.vet;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.samples.petclinic.system.Database;

/**
 * Repository class for {@link Vet} domain objects, in plain SQL. The vets never change while the application runs:
 * they are read once.
 */
public class VetRepository {

    private final Database db;
    private volatile Collection<Vet> all;

    public VetRepository(Database db) {
        this.db = db;
    }

    /**
     * Retrieve all {@link Vet}s from the data store, with their specialties.
     */
    public Collection<Vet> findAll() {
        Collection<Vet> vets = all;
        if (vets == null) {
            vets = load();
            all = vets;
        }
        return vets;
    }

    private Collection<Vet> load() {
        Map<Integer, Vet> vets = new LinkedHashMap<>();
        db.forEach("SELECT id, first_name, last_name FROM vets ORDER BY id", rs -> {
            Vet vet = new Vet();
            vet.setId(rs.getInt("id"));
            vet.setFirstName(rs.getString("first_name"));
            vet.setLastName(rs.getString("last_name"));
            vets.put(vet.getId(), vet);
        });
        db.forEach("""
                SELECT vs.vet_id, s.id, s.name FROM vet_specialties vs
                JOIN specialties s ON s.id = vs.specialty_id""", rs -> {
            Specialty specialty = new Specialty();
            specialty.setId(rs.getInt("id"));
            specialty.setName(rs.getString("name"));
            vets.get(rs.getInt("vet_id")).addSpecialty(specialty);
        });
        return java.util.List.copyOf(vets.values());
    }
}
