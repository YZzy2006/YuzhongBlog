package com.ticketingsystem.yuzhonblog.repository;

import com.ticketingsystem.yuzhonblog.entity.Subscriber;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubscriberRepository extends JpaRepository<Subscriber, Long> {

    Optional<Subscriber> findByEmail(String email);

    List<Subscriber> findByStatus(String status);

    Page<Subscriber> findByStatus(String status, Pageable pageable);

    Page<Subscriber> findByStatusIn(Collection<String> statuses, Pageable pageable);

    Page<Subscriber> findByEmailContainingIgnoreCase(String keyword, Pageable pageable);

    Page<Subscriber> findByStatusAndEmailContainingIgnoreCase(String status, String keyword, Pageable pageable);

    long countByStatus(String status);

    Optional<Subscriber> findByUnsubscribeToken(String token);

    Optional<Subscriber> findByConfirmToken(String token);
}
