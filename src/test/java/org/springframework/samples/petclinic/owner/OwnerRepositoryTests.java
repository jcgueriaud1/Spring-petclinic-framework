package org.springframework.samples.petclinic.owner;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.samples.petclinic.system.Database;
import org.springframework.samples.petclinic.vet.VetRepository;

/** Each test has its own in-memory database, loaded from the application's scripts. */
class OwnerRepositoryTests {

    private Database database;
    private OwnerRepository owners;
    private VetRepository vets;

    @BeforeEach
    void createDatabase() {
        database = Database.inMemory("test-" + UUID.randomUUID());
        owners = new OwnerRepository(database);
        vets = new VetRepository(database);
    }

    @AfterEach
    void dropDatabase() {
        database.close();
    }

    @Test
    void findsOwnersByLastNamePrefixIgnoringCase() {
        assertThat(owners.findByLastName("Davis")).hasSize(2);
        assertThat(owners.findByLastName("dav")).hasSize(2);
        assertThat(owners.findByLastName("Daviss")).isEmpty();
        assertThat(owners.findByLastName("")).hasSize(10);
    }

    @Test
    void loadsOwnerWithPetsAndVisits() {
        Owner owner = owners.findById(6).orElseThrow();
        assertThat(owner.getLastName()).isEqualTo("Coleman");
        assertThat(owner.getPets()).hasSize(2);
        Pet samantha = owner.getPet("Samantha");
        assertThat(samantha.getType().getName()).isEqualTo("cat");
        assertThat(samantha.getVisits()).extracting(Visit::getDescription).containsExactly("spayed", "rabies shot");
    }

    @Test
    void insertsOwner() {
        Owner owner = new Owner();
        owner.setFirstName("Sam");
        owner.setLastName("Schultz");
        owner.setAddress("4, Evans Street");
        owner.setCity("Wollongong");
        owner.setTelephone("4444444444");
        Owner saved = owners.save(owner);
        assertThat(saved.getId()).isNotNull();
        assertThat(owners.findByLastName("Schultz")).hasSize(1);
    }

    @Test
    void addsPetAndVisitThroughOwner() {
        Owner owner = owners.findById(6).orElseThrow();
        List<PetType> types = owners.findPetTypes();
        Pet pet = new Pet();
        pet.setName("bowser");
        pet.setType(types.get(0));
        pet.setBirthDate(LocalDate.now());
        owner.addPet(pet);
        owners.save(owner);

        Owner reloaded = owners.findById(6).orElseThrow();
        assertThat(reloaded.getPets()).hasSize(3);
        Pet bowser = reloaded.getPet("bowser");
        assertThat(bowser.getId()).isNotNull();

        Visit visit = new Visit();
        visit.setDescription("test");
        bowser.addVisit(visit);
        owners.save(reloaded);
        assertThat(owners.findById(6).orElseThrow().getPet("bowser").getVisits()).hasSize(1);
    }

    @Test
    void findsVetsWithSpecialties() {
        assertThat(vets.findAll()).hasSize(6);
        assertThat(vets.findAll()).filteredOn(v -> v.getLastName().equals("Douglas")).singleElement()
                .extracting(v -> v.getSpecialtiesAsText()).isEqualTo("dentistry, surgery");
    }
}
