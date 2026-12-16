package com.song.my_pim.it;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ArticleControllerIT extends AbstractPostgresIT {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    @Transactional
    void returnsOnlyRequestedClientIncludingSoftDeletedArticles() throws Exception {
        jdbc.update("""
                insert into article (client, article_type, article_no, product_no, deleted,
                                     creation_time, update_time, creation_user, update_user)
                values (13, 'Article', 'IT-13-active', 'IT-13-product', false, now(), now(), 'test', 'test'),
                       (13, 'Article', 'IT-13-deleted', 'IT-13-product', true, now(), now(), 'test', 'test')
                """);

        mvc.perform(get("/api/articles").param("client", "13"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].client", everyItem(is(13))))
                .andExpect(jsonPath("$[0].articleNo").value("IT-13-active"))
                .andExpect(jsonPath("$[0].articleType").value("Article"))
                .andExpect(jsonPath("$[0].deleted").value(false))
                .andExpect(jsonPath("$[1].articleNo").value("IT-13-deleted"))
                .andExpect(jsonPath("$[1].deleted").value(true));
    }

    @Test
    void requiresClient() throws Exception {
        mvc.perform(get("/api/articles"))
                .andExpect(status().isBadRequest());
    }
}
