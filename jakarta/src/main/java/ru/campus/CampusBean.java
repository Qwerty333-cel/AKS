package ru.campus;

import jakarta.ejb.*;
import jakarta.persistence.*;

@Stateless
@LocalBean
public class CampusBean extends Catalog {
    @PersistenceContext(unitName="campus")
    private EntityManager em;

    @Override protected EntityManager db() { return em; }

    @Override protected void changed(String action, String type, Long id, Object snapshot) {
        System.getLogger("campus").log(System.Logger.Level.INFO, action + " " + type + " " + id);
    }
}
