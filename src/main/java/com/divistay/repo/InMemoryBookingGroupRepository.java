package com.divistay.repo;

import com.divistay.domain.BookingGroup;
import com.divistay.domain.DomainException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps groups in memory. The rest of the code only sees {@link BookingGroupRepository},
 * so a database-backed implementation (e.g. Spring Data JPA) can replace this without
 * changing the services.
 */
public class InMemoryBookingGroupRepository implements BookingGroupRepository {

    /** Groups live in memory, so there is a ceiling. Finished groups make room first. */
    static final int MAX_GROUPS = 2000;

    private final Map<String, BookingGroup> groups = new ConcurrentHashMap<>();

    @Override
    public synchronized void save(BookingGroup group) {
        if (!groups.containsKey(group.id()) && groups.size() >= MAX_GROUPS) {
            groups.values().stream()
                    .filter(g -> g.status().isFinished())
                    .sorted(Comparator.comparing(BookingGroup::createdAt))
                    .limit(groups.size() - MAX_GROUPS + 1L)
                    .map(BookingGroup::id)
                    .toList()
                    .forEach(groups::remove);
            if (groups.size() >= MAX_GROUPS) {
                throw new DomainException("DiviStay is busy right now. Please try again in a little while.");
            }
        }
        groups.put(group.id(), group);
    }

    @Override
    public Optional<BookingGroup> findById(String id) {
        return Optional.ofNullable(groups.get(id));
    }

    @Override
    public Optional<BookingGroup> findByDashboardTokenHash(String hash) {
        return groups.values().stream().filter(g -> g.dashboardTokenHash().equals(hash)).findFirst();
    }

    @Override
    public Optional<BookingGroup> findByPaymentTokenHash(String hash) {
        return groups.values().stream().filter(g -> g.memberByTokenHash(hash).isPresent()).findFirst();
    }

    @Override
    public List<BookingGroup> findUnfinished() {
        return groups.values().stream().filter(g -> !g.status().isFinished()).toList();
    }

    @Override
    public List<BookingGroup> findAll() {
        return groups.values().stream().sorted(Comparator.comparing(BookingGroup::createdAt).reversed()).toList();
    }
}
