package com.song.my_pim.dto.article;

public record ArticleListItem(Long id, String articleNo, String articleType, Integer client, boolean deleted) {
}
