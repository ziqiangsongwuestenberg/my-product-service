package com.song.my_pim.web.article;

import com.song.my_pim.dto.article.ArticleListItem;
import com.song.my_pim.service.article.ArticleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {
    private final ArticleService articleService;

    @GetMapping
    public List<ArticleListItem> listArticles(@RequestParam("client") Integer client) {
        return articleService.listArticles(client);
    }
}
