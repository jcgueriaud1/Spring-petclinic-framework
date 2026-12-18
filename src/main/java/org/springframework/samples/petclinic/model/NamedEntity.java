package org.springframework.samples.petclinic.model;

import jakarta.validation.constraints.NotBlank;

/**
 * Simple JavaBean domain object adding a name property to {@link BaseEntity}.
 */
public class NamedEntity extends BaseEntity {

    @NotBlank
    private String name;

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return this.getName();
    }
}
