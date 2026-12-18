package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Repository class for {@link Owner} domain objects, with their pets and visits, in plain SQL ({@link JdbcClient}).
 * An owner is always loaded whole: its pets (by name), each pet's type and its visits, in one query per table for any
 * number of owners.
 */
@Repository
public class OwnerRepository {

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    public OwnerRepository(JdbcClient jdbc, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    /**
     * Retrieve all {@link PetType}s from the data store.
     */
    public List<PetType> findPetTypes() {
        return jdbc.sql("SELECT id, name FROM types ORDER BY name").query((rs, row) -> {
            PetType type = new PetType();
            type.setId(rs.getInt("id"));
            type.setName(rs.getString("name"));
            return type;
        }).list();
    }

    /**
     * Retrieve {@link Owner}s from the data store by last name, returning all owners whose last name
     * <i>starts</i> with the given name, ignoring case.
     */
    public List<Owner> findByLastName(String lastName) {
        List<Owner> owners = jdbc.sql("""
                SELECT id, first_name, last_name, address, city, telephone FROM owners
                WHERE LOWER(last_name) LIKE LOWER(CONCAT(:lastName, '%'))
                ORDER BY last_name, first_name""")
                .param("lastName", lastName).query((rs, row) -> owner(rs)).list();
        return withPets(owners);
    }

    public Optional<Owner> findById(Integer id) {
        List<Owner> owners = jdbc.sql("SELECT id, first_name, last_name, address, city, telephone FROM owners WHERE id = :id")
                .param("id", id).query((rs, row) -> owner(rs)).list();
        return withPets(owners).stream().findFirst();
    }

    /**
     * Inserts or updates the owner, and inserts or updates its pets and inserts their new visits.
     */
    public Owner save(Owner owner) {
        return transactions.execute(status -> {
            if (owner.isNew()) {
                owner.setId(insert("""
                        INSERT INTO owners (first_name, last_name, address, city, telephone)
                        VALUES (:firstName, :lastName, :address, :city, :telephone)""", ownerParams(owner)));
            } else {
                Map<String, Object> params = ownerParams(owner);
                params.put("id", owner.getId());
                jdbc.sql("""
                        UPDATE owners SET first_name = :firstName, last_name = :lastName, address = :address,
                        city = :city, telephone = :telephone WHERE id = :id""").params(params).update();
            }
            for (Pet pet : owner.getPets()) {
                Map<String, Object> params = new HashMap<>();
                params.put("name", pet.getName());
                params.put("birthDate", pet.getBirthDate());
                params.put("typeId", pet.getType() == null ? null : pet.getType().getId());
                params.put("ownerId", owner.getId());
                if (pet.isNew()) {
                    pet.setId(insert("""
                            INSERT INTO pets (name, birth_date, type_id, owner_id)
                            VALUES (:name, :birthDate, :typeId, :ownerId)""", params));
                } else {
                    params.put("id", pet.getId());
                    jdbc.sql("UPDATE pets SET name = :name, birth_date = :birthDate, type_id = :typeId WHERE id = :id")
                            .params(params).update();
                }
                for (Visit visit : pet.getVisits()) {
                    if (visit.isNew()) {
                        Map<String, Object> visitParams = new HashMap<>();
                        visitParams.put("petId", pet.getId());
                        visitParams.put("date", visit.getDate());
                        visitParams.put("description", visit.getDescription());
                        visit.setId(insert("""
                                INSERT INTO visits (pet_id, visit_date, description)
                                VALUES (:petId, :date, :description)""", visitParams));
                    }
                }
            }
            return owner;
        });
    }

    public long count() {
        return jdbc.sql("SELECT COUNT(*) FROM owners").query(Long.class).single();
    }

    private Integer insert(String sql, Map<String, Object> params) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.sql(sql).params(params).update(keys, "id");
        return keys.getKeyAs(Integer.class);
    }

    private static Map<String, Object> ownerParams(Owner owner) {
        Map<String, Object> params = new HashMap<>();
        params.put("firstName", owner.getFirstName());
        params.put("lastName", owner.getLastName());
        params.put("address", owner.getAddress());
        params.put("city", owner.getCity());
        params.put("telephone", owner.getTelephone());
        return params;
    }

    private static Owner owner(java.sql.ResultSet rs) throws java.sql.SQLException {
        Owner owner = new Owner();
        owner.setId(rs.getInt("id"));
        owner.setFirstName(rs.getString("first_name"));
        owner.setLastName(rs.getString("last_name"));
        owner.setAddress(rs.getString("address"));
        owner.setCity(rs.getString("city"));
        owner.setTelephone(rs.getString("telephone"));
        return owner;
    }

    /** Loads the pets of the owners, each with its type and visits. */
    private List<Owner> withPets(List<Owner> owners) {
        if (owners.isEmpty()) {
            return owners;
        }
        Map<Integer, Owner> byId = new HashMap<>();
        owners.forEach(owner -> byId.put(owner.getId(), owner));
        Map<Integer, Pet> pets = new HashMap<>();
        jdbc.sql("""
                SELECT p.id, p.name, p.birth_date, p.owner_id, t.id AS type_id, t.name AS type_name
                FROM pets p JOIN types t ON t.id = p.type_id
                WHERE p.owner_id IN (:owners) ORDER BY p.name""")
                .param("owners", new ArrayList<>(byId.keySet())).query(rs -> {
                    Pet pet = new Pet();
                    pet.setId(rs.getInt("id"));
                    pet.setName(rs.getString("name"));
                    pet.setBirthDate(rs.getObject("birth_date", LocalDate.class));
                    PetType type = new PetType();
                    type.setId(rs.getInt("type_id"));
                    type.setName(rs.getString("type_name"));
                    pet.setType(type);
                    byId.get(rs.getInt("owner_id")).addPet(pet);
                    pets.put(pet.getId(), pet);
                });
        if (!pets.isEmpty()) {
            jdbc.sql("SELECT id, pet_id, visit_date, description FROM visits WHERE pet_id IN (:pets) ORDER BY visit_date DESC")
                    .param("pets", new ArrayList<>(pets.keySet())).query(rs -> {
                        Visit visit = new Visit();
                        visit.setId(rs.getInt("id"));
                        visit.setDate(rs.getObject("visit_date", LocalDate.class));
                        visit.setDescription(rs.getString("description"));
                        pets.get(rs.getInt("pet_id")).addVisit(visit);
                    });
        }
        return owners;
    }
}
