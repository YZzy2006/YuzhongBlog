package com.ticketingsystem.yuzhonblog.repository;

import com.ticketingsystem.yuzhonblog.entity.ArticleLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ArticleLikeRepository extends JpaRepository<ArticleLike, Long> {

    Optional<ArticleLike> findByArticleIdAndIpAddress(Long articleId, String ipAddress);

    boolean existsByArticleIdAndIpAddress(Long articleId, String ipAddress);

    @Modifying
    @Query("DELETE FROM ArticleLike al WHERE al.article.id = :articleId")
    void deleteByArticleId(@Param("articleId") Long articleId);
}
