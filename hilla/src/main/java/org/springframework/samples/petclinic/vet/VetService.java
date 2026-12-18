package org.springframework.samples.petclinic.vet;

import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.hilla.BrowserCallable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.springframework.jdbc.core.simple.JdbcClient;

/** The veterinarians, read once: nothing changes them. */
@BrowserCallable
@AnonymousAllowed
public class VetService {

    /** A row of the veterinarians grid: sorted by {@code sortName}, last name first. */
    public record VetRow(String name, String sortName, String specialties) {
    }

    private final JdbcClient jdbc;
    private volatile List<VetRow> vets;

    public VetService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<VetRow> list() {
        List<VetRow> cached = vets;
        if (cached == null) {
            cached = vets = load();
        }
        return cached;
    }

    private List<VetRow> load() {
        Map<Integer, String[]> names = new LinkedHashMap<>();
        jdbc.sql("SELECT id, first_name, last_name FROM vets ORDER BY id").query(rs -> {
            names.put(rs.getInt(1), new String[] { rs.getString(2), rs.getString(3) });
        });
        Map<Integer, TreeSet<String>> specialties = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT vs.vet_id, s.name FROM vet_specialties vs JOIN specialties s ON s.id = vs.specialty_id""")
                .query(rs -> {
                    specialties.computeIfAbsent(rs.getInt(1), id -> new TreeSet<>()).add(rs.getString(2));
                });
        return names.entrySet().stream().map(vet -> {
            String first = vet.getValue()[0];
            String last = vet.getValue()[1];
            TreeSet<String> own = specialties.get(vet.getKey());
            return new VetRow(first + " " + last, last + " " + first, own == null ? "none" : String.join(", ", own));
        }).toList();
    }
}
