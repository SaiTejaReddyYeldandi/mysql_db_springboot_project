package com.saiteja.operations.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseTest {

    @Test
    void mapsSpringPageMetadata() {
        var source = new PageImpl<>(List.of("one", "two"), PageRequest.of(1, 2), 5);

        var response = PageResponse.from(source);

        assertThat(response.content()).containsExactly("one", "two");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.first()).isFalse();
        assertThat(response.last()).isFalse();
    }
}

