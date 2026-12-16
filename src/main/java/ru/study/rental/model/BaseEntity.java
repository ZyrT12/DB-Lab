package ru.study.rental.model;

import org.hibernate.proxy.HibernateProxy;

public abstract class BaseEntity {
    public abstract Long getId();

    private static Class<?> entityType(Object entity) {
        if (entity instanceof HibernateProxy proxy) {
            return proxy.getHibernateLazyInitializer().getPersistentClass();
        }
        return entity.getClass();
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BaseEntity entity) || entityType(this) != entityType(entity)) return false;
        return getId() != null && getId().equals(entity.getId());
    }

    @Override
    public final int hashCode() {
        return entityType(this).hashCode();
    }
}
