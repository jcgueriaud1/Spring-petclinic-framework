package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.samples.petclinic.system.Database;

/**
 * Repository class for {@link Owner} domain objects, with their pets and visits, in plain SQL. An owner is always
 * loaded whole: its pets (by name), each pet's type and its visits, in one query per table for any number of owners.
 */
public class OwnerRepository {

    private static final String OWNER_COLUMNS = "id, first_name, last_name, address, city, telephone";

    private final Database db;

    public OwnerRepository(Database db) {
        this.db = db;
    }

    /**
     * Retrieve all {@link PetType}s from the data store.
     */
    public List<PetType> findPetTypes() {
        return db.query("SELECT id, name FROM types ORDER BY name", rs -> {
            PetType type = new PetType();
            type.setId(rs.getInt("id"));
            type.setName(rs.getString("name"));
            return type;
        });
    }

    /**
     * Retrieve {@link Owner}s from the data store by last name, returning all owners whose last name
     * <i>starts</i> with the given name, ignoring case.
     */
    public List<Owner> findByLastName(String lastName) {
        List<Owner> owners = db.query("SELECT " + OWNER_COLUMNS + """
                 FROM owners WHERE LOWER(last_name) LIKE LOWER(CONCAT(?, '%'))
                ORDER BY last_name, first_name""", OwnerRepository::owner, lastName);
        return withPets(owners);
    }

    public Optional<Owner> findById(Integer id) {
        List<Owner> owners = db.query("SELECT " + OWNER_COLUMNS + " FROM owners WHERE id = ?", OwnerRepository::owner, id);
        return withPets(owners).stream().findFirst();
    }

    /**
     * Inserts or updates the owner, and inserts or updates its pets and inserts their new visits.
     */
    public Owner save(Owner owner) {
        return db.inTransaction(() -> {
            if (owner.isNew()) {
                owner.setId(db.insert("""
                        INSERT INTO owners (first_name, last_name, address, city, telephone) VALUES (?, ?, ?, ?, ?)""",
                        owner.getFirstName(), owner.getLastName(), owner.getAddress(), owner.getCity(),
                        owner.getTelephone()));
            } else {
                db.update("""
                        UPDATE owners SET first_name = ?, last_name = ?, address = ?, city = ?, telephone = ?
                        WHERE id = ?""", owner.getFirstName(), owner.getLastName(), owner.getAddress(),
                        owner.getCity(), owner.getTelephone(), owner.getId());
            }
            for (Pet pet : owner.getPets()) {
                Integer typeId = pet.getType() == null ? null : pet.getType().getId();
                if (pet.isNew()) {
                    pet.setId(db.insert("INSERT INTO pets (name, birth_date, type_id, owner_id) VALUES (?, ?, ?, ?)",
                            pet.getName(), pet.getBirthDate(), typeId, owner.getId()));
                } else {
                    db.update("UPDATE pets SET name = ?, birth_date = ?, type_id = ? WHERE id = ?",
                            pet.getName(), pet.getBirthDate(), typeId, pet.getId());
                }
                for (Visit visit : pet.getVisits()) {
                    if (visit.isNew()) {
                        visit.setId(db.insert("INSERT INTO visits (pet_id, visit_date, description) VALUES (?, ?, ?)",
                                pet.getId(), visit.getDate(), visit.getDescription()));
                    }
                }
            }
            return owner;
        });
    }

    public long count() {
        return db.query("SELECT COUNT(*) FROM owners", rs -> rs.getLong(1)).get(0);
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
        List<Integer> ownerIds = new ArrayList<>(byId.keySet());
        db.forEach("""
                SELECT p.id, p.name, p.birth_date, p.owner_id, t.id AS type_id, t.name AS type_name
                FROM pets p JOIN types t ON t.id = p.type_id
                WHERE p.owner_id IN (""" + Database.placeholders(ownerIds) + ") ORDER BY p.name", rs -> {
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
                }, ownerIds);
        if (!pets.isEmpty()) {
            List<Integer> petIds = new ArrayList<>(pets.keySet());
            db.forEach("SELECT id, pet_id, visit_date, description FROM visits WHERE pet_id IN ("
                    + Database.placeholders(petIds) + ") ORDER BY visit_date DESC", rs -> {
                        Visit visit = new Visit();
                        visit.setId(rs.getInt("id"));
                        visit.setDate(rs.getObject("visit_date", LocalDate.class));
                        visit.setDescription(rs.getString("description"));
                        pets.get(rs.getInt("pet_id")).addVisit(visit);
                    }, petIds);
        }
        return owners;
    }
}
