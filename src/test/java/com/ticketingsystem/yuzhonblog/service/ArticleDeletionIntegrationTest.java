package com.ticketingsystem.yuzhonblog.service;

import com.ticketingsystem.yuzhonblog.entity.Article;
import com.ticketingsystem.yuzhonblog.entity.ArticleLike;
import com.ticketingsystem.yuzhonblog.entity.ArticleTag;
import com.ticketingsystem.yuzhonblog.entity.Tag;
import com.ticketingsystem.yuzhonblog.repository.ArticleLikeRepository;
import com.ticketingsystem.yuzhonblog.repository.ArticleRepository;
import com.ticketingsystem.yuzhonblog.repository.ArticleTagRepository;
import com.ticketingsystem.yuzhonblog.repository.TagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:article-deletion;DB_CLOSE_DELAY=-1;MODE=MYSQL")
@ActiveProfiles("test")
class ArticleDeletionIntegrationTest {
    @Autowired private ArticleService articleService;
    @Autowired private ArticleRepository articleRepository;
    @Autowired private ArticleLikeRepository articleLikeRepository;
    @Autowired private ArticleTagRepository articleTagRepository;
    @Autowired private TagRepository tagRepository;
    @Autowired private PlatformTransactionManager transactionManager;
    @MockitoBean private OssService ossService;

    @BeforeEach
    void setUp() {
        articleLikeRepository.deleteAll();
        articleTagRepository.deleteAll();
        articleRepository.deleteAll();
        tagRepository.deleteAll();
    }

    @Test
    void delete_ArticleHasLikesAndTags_RemovesAssociationsAndKeepsListUsable() {
        Article deleted = saveArticle("to-delete", null);
        Article retained = saveArticle("to-keep", null);
        ArticleLike deletedLike = saveLike(deleted);
        ArticleLike retainedLike = saveLike(retained);
        Tag tag = new Tag();
        tag.setName("shared-tag");
        tag = tagRepository.saveAndFlush(tag);
        ArticleTag deletedTag = saveArticleTag(deleted, tag);
        ArticleTag retainedTag = saveArticleTag(retained, tag);

        articleService.delete(deleted.getId());

        assertThat(articleRepository.existsById(deleted.getId())).isFalse();
        assertThat(articleLikeRepository.existsById(deletedLike.getId())).isFalse();
        assertThat(articleTagRepository.existsById(deletedTag.getId())).isFalse();
        assertThat(articleRepository.existsById(retained.getId())).isTrue();
        assertThat(articleLikeRepository.existsById(retainedLike.getId())).isTrue();
        assertThat(articleTagRepository.existsById(retainedTag.getId())).isTrue();
        assertThat(tagRepository.existsById(tag.getId())).isTrue();
        var list = articleService.getAdminList(0, 10, null, null, null, null);
        assertThat(list.getTotalElements()).isEqualTo(1);
        assertThat(list.getContent()).singleElement().satisfies(item -> {
            assertThat(item.getId()).isEqualTo(retained.getId());
            assertThat(item.getTags()).singleElement()
                    .satisfies(info -> assertThat(info.getName()).isEqualTo("shared-tag"));
        });
    }

    @Test
    void delete_ArticleWithoutAssociations_LeavesEmptyList() {
        Article article = saveArticle("no-associations", null);

        articleService.delete(article.getId());

        assertThat(articleService.getAdminList(0, 10, null, null, null, null).getContent()).isEmpty();
    }

    @Test
    void delete_TransactionRollsBack_PreservesArticleAndCover() {
        Article article = saveArticle("rollback", "https://oss.example/cover.png");
        ArticleLike like = saveLike(article);
        Tag tag = new Tag();
        tag.setName("rollback-tag");
        tag = tagRepository.saveAndFlush(tag);
        ArticleTag articleTag = saveArticleTag(article, tag);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            articleService.delete(article.getId());
            status.setRollbackOnly();
        });

        assertThat(articleRepository.existsById(article.getId())).isTrue();
        assertThat(articleLikeRepository.existsById(like.getId())).isTrue();
        assertThat(articleTagRepository.existsById(articleTag.getId())).isTrue();
        verifyNoInteractions(ossService);
    }

    @Test
    void delete_TransactionCommits_DeletesCoverOnlyAfterCommit() {
        String cover = "https://oss.example/cover.png";
        Article article = saveArticle("commit", cover);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            articleService.delete(article.getId());
            verifyNoInteractions(ossService);
        });

        assertThat(articleRepository.existsById(article.getId())).isFalse();
        verify(ossService).deleteFile(cover);
    }

    @Test
    void delete_OssCleanupFails_StillDeletesArticle() {
        String cover = "https://oss.example/cover.png";
        Article article = saveArticle("oss-failure", cover);
        doThrow(new IllegalStateException("OSS unavailable")).when(ossService).deleteFile(cover);

        articleService.delete(article.getId());

        assertThat(articleRepository.existsById(article.getId())).isFalse();
    }

    private Article saveArticle(String slug, String cover) {
        Article article = new Article();
        article.setTitle(slug);
        article.setSlug(slug);
        article.setCoverImage(cover);
        return articleRepository.saveAndFlush(article);
    }

    private ArticleLike saveLike(Article article) {
        ArticleLike like = new ArticleLike();
        like.setArticle(article);
        like.setIpAddress("127.0.0.1");
        return articleLikeRepository.saveAndFlush(like);
    }

    private ArticleTag saveArticleTag(Article article, Tag tag) {
        ArticleTag articleTag = new ArticleTag();
        articleTag.setArticle(article);
        articleTag.setTag(tag);
        return articleTagRepository.saveAndFlush(articleTag);
    }
}
