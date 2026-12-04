package whm.dao;

import jakarta.persistence.EntityManager;
import whm.entity.User;

import java.util.HashSet;
import java.util.Set;

public class UserDAOImpl extends CrudDAO<User, Integer> implements UserDAO {
    public UserDAOImpl() { super(User.class); }

    @Override
    public User findByUsername(String username) {
        try (EntityManager em = XJpa.em()) {
            return em.createQuery("FROM User u WHERE u.username = :un", User.class)
                     .setParameter("un", username)
                     .getResultStream().findFirst().orElse(null);
        }
    }

    @Override
    public User findByEmail(String email) {
        try (EntityManager em = XJpa.em()) {
            return em.createQuery("FROM User u WHERE u.email = :em", User.class)
                     .setParameter("em", email)
                     .getResultStream().findFirst().orElse(null);
        }
    }

    @Override
    public long countDocuments(Integer userId) {
        try (EntityManager em = XJpa.em()) {
            User u = em.getReference(User.class, userId);
            long receipts = em.createQuery(
                    "SELECT COUNT(r) FROM Receipt r WHERE r.createdBy = :u OR r.approvedBy = :u", Long.class)
                    .setParameter("u", u).getSingleResult();
            long issues = em.createQuery(
                    "SELECT COUNT(i) FROM Issue i WHERE i.createdBy = :u OR i.approvedBy = :u", Long.class)
                    .setParameter("u", u).getSingleResult();
            return receipts + issues;
        }
    }

    @Override
    public Set<Integer> findIdsWithoutDocuments() {
        try (EntityManager em = XJpa.em()) {
            return new HashSet<>(em.createQuery(
                    "SELECT u.userId FROM User u "
                  + "WHERE NOT EXISTS (SELECT 1 FROM Receipt r WHERE r.createdBy = u OR r.approvedBy = u) "
                  + "AND NOT EXISTS (SELECT 1 FROM Issue i WHERE i.createdBy = u OR i.approvedBy = u)", Integer.class)
                    .getResultList());
        }
    }

    @Override
    public long countActiveAdmins() {
        try (EntityManager em = XJpa.em()) {
            return em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE u.role.roleId = 1 AND u.isActive = true", Long.class)
                    .getSingleResult();
        }
    }
}
