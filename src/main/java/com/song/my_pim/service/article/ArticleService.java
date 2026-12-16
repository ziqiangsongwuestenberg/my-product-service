package com.song.my_pim.service.article;

import com.song.my_pim.dto.article.ArticleListItem;
import com.song.my_pim.repository.ArticleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleRepository articleRepository;

    @Transactional(readOnly = true)
    public List<ArticleListItem> listArticles(Integer client) {
        return articleRepository.findByClientOrderByIdAsc(client).stream()
                .map(article -> new ArticleListItem(article.getId(), article.getArticleNo(),
                        article.getArticleType(), article.getClient(), article.getDeleted()))
                .toList();
    }
}
