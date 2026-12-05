package org.springframework.samples.petclinic.owner;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import org.springframework.samples.petclinic.model.NamedEntity;

/**
 * Pet type, e.g. cat, dog, bird...
 */
@Entity
@Table(name = "types")
public class PetType extends NamedEntity {
}
