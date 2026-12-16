package ru.study.rental.service;

import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.study.rental.dto.BranchDirectory;
import ru.study.rental.dto.BranchDirectory.BranchCard;
import ru.study.rental.model.Branch;
import ru.study.rental.web.NotFoundException;

@Service
public class BranchCatalogService {
    private static final Logger log = LoggerFactory.getLogger(BranchCatalogService.class);
    private final EntityManager em;
    public BranchCatalogService(EntityManager em) { this.em = em; }

    @Cacheable(cacheNames = "branches", key = "'all'")
    @Transactional(readOnly = true)
    public BranchDirectory getDirectory() {
        log.info("CACHE MISS: справочник филиалов из PostgreSQL");
        return new BranchDirectory(em.createQuery("select b from Branch b order by b.id", Branch.class)
                .getResultList().stream().map(BranchCatalogService::card).toList());
    }

    @CacheEvict(cacheNames = "branches", key = "'all'")
    @Transactional
    public BranchCard updateAddress(Long id, String address) {
        // JPQL UPDATE: модель и репозитории ДЗ 1 не меняются.
        int updated = em.createQuery("update Branch b set b.address = :address where b.id = :id")
                .setParameter("address", address.trim()).setParameter("id", id).executeUpdate();
        if (updated == 0) throw new NotFoundException("Филиал не найден: " + id);
        return card(em.find(Branch.class, id));
    }

    private static BranchCard card(Branch b) { return new BranchCard(b.getId(), b.getName(), b.getAddress()); }
}
