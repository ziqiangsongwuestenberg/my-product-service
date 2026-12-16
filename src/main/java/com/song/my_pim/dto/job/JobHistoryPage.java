package com.song.my_pim.dto.job;

import java.util.List;

public record JobHistoryPage(List<JobHistoryItem> content, int page, int size, long totalElements) {
}
