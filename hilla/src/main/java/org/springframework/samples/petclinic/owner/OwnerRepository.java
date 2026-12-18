package org.springframework.samples.petclinic.owner;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.samples.petclinic.owner.OwnerService.OwnerDetails;
import org.springframework.samples.petclinic.owner.OwnerService.OwnerForm;
import org.springframework.samples.petclinic.owner.OwnerService.PetDetails;
import org.springframework.samples.petclinic.owner.OwnerService.PetForm;
import org.springframework.samples.petclinic.owner.OwnerService.VisitForm;
import org.springframework.samples.petclinic.owner.OwnerService.VisitRow;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * The owners, their pets and their visits, in plain SQL. An owner is always read whole: the pets by name, with
 * their visits by date, in one query per table for any number of owners.
 */
@Repository
public class OwnerRepository {

    private static final String OWNER_COLUMNS = "id, first_name, last_name, address, city, telephone";

    private final JdbcClient jdbc;

    public OwnerRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<String> petTypes() {
        return jdbc.sql("SELECT name FROM types ORDER BY name").query(String.class).list();
    }

    public List<OwnerDetails> findByLastName(String lastName) {
        return withPets(jdbc.sql("SELECT " + OWNER_COLUMNS + """
                 FROM owners WHERE LOWER(last_name) LIKE LOWER(CONCAT(?, '%'))
                ORDER BY last_name, first_name""").param(lastName).query(OwnerRepository::owner).list());
    }

    public Optional<OwnerDetails> findById(int id) {
        return withPets(jdbc.sql("SELECT " + OWNER_COLUMNS + " FROM owners WHERE id = ?").param(id)
                .query(OwnerRepository::owner).list()).stream().findFirst();
    }

    /** Inserts or updates the owner; returns the owner's id. */
    public int save(OwnerForm owner) {
        if (owner.id() == null) {
            GeneratedKeyHolder key = new GeneratedKeyHolder();
            jdbc.sql("INSERT INTO owners (first_name, last_name, address, city, telephone) VALUES (?, ?, ?, ?, ?)")
                    .params(owner.firstName(), owner.lastName(), owner.address(), owner.city(), owner.telephone())
                    .update(key, "id");
            return key.getKey().intValue();
        }
        jdbc.sql("UPDATE owners SET first_name = ?, last_name = ?, address = ?, city = ?, telephone = ? WHERE id = ?")
                .params(owner.firstName(), owner.lastName(), owner.address(), owner.city(), owner.telephone(),
                        owner.id())
                .update();
        return owner.id();
    }

    @Transactional
    public void savePet(int ownerId, PetForm pet) {
        int type = jdbc.sql("SELECT id FROM types WHERE name = ?").param(pet.type()).query(Integer.class).single();
        if (pet.id() == null) {
            jdbc.sql("INSERT INTO pets (name, birth_date, type_id, owner_id) VALUES (?, ?, ?, ?)")
                    .params(pet.name().strip(), pet.birthDate(), type, ownerId).update();
        } else {
            jdbc.sql("UPDATE pets SET name = ?, birth_date = ?, type_id = ? WHERE id = ? AND owner_id = ?")
                    .params(pet.name().strip(), pet.birthDate(), type, pet.id(), ownerId).update();
        }
    }

    public void addVisit(int petId, VisitForm visit) {
        jdbc.sql("INSERT INTO visits (pet_id, visit_date, description) VALUES (?, ?, ?)")
                .params(petId, visit.date(), visit.description()).update();
    }

    private List<OwnerDetails> withPets(List<OwnerDetails> owners) {
        if (owners.isEmpty()) {
            return owners;
        }
        String ids = placeholders(owners.size());
        Object[] ownerIds = owners.stream().map(OwnerDetails::id).toArray();

        record PetRow(int id, int ownerId, String name, LocalDate birthDate, String type) {
        }
        List<PetRow> pets = jdbc.sql("""
                SELECT p.id, p.owner_id, p.name, p.birth_date, t.name AS type
                  FROM pets p JOIN types t ON t.id = p.type_id
                 WHERE p.owner_id IN (%s) ORDER BY p.name""".formatted(ids)).params(ownerIds)
                .query((rs, n) -> new PetRow(rs.getInt(1), rs.getInt(2), rs.getString(3),
                        rs.getObject(4, LocalDate.class), rs.getString(5)))
                .list();

        Map<Integer, List<VisitRow>> visits = new HashMap<>();
        if (!pets.isEmpty()) {
            jdbc.sql("SELECT pet_id, visit_date, description FROM visits WHERE pet_id IN (%s) ORDER BY visit_date, id"
                    .formatted(placeholders(pets.size()))).params(pets.stream().map(PetRow::id).toArray())
                    .query(rs -> {
                        visits.computeIfAbsent(rs.getInt(1), id -> new ArrayList<>())
                                .add(new VisitRow(rs.getObject(2, LocalDate.class), rs.getString(3)));
                    });
        }

        Map<Integer, List<PetDetails>> byOwner = new HashMap<>();
        for (PetRow pet : pets) {
            byOwner.computeIfAbsent(pet.ownerId(), id -> new ArrayList<>()).add(new PetDetails(pet.id(), pet.name(),
                    pet.birthDate(), pet.type(), visits.getOrDefault(pet.id(), List.of())));
        }
        return owners.stream().map(owner -> new OwnerDetails(owner.id(), owner.firstName(), owner.lastName(),
                owner.address(), owner.city(), owner.telephone(), byOwner.getOrDefault(owner.id(), List.of())))
                .toList();
    }

    private static OwnerDetails owner(ResultSet rs, int row) throws SQLException {
        return new OwnerDetails(rs.getInt("id"), rs.getString("first_name"), rs.getString("last_name"),
                rs.getString("address"), rs.getString("city"), rs.getString("telephone"), List.of());
    }

    private static String placeholders(int count) {
        return String.join(", ", Collections.nCopies(count, "?"));
    }
}
