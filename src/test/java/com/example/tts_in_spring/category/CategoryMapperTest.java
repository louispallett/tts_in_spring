package com.example.tts_in_spring.category;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.util.ReflectionTestUtils;
import com.example.tts_in_spring.category.dto.CategoryResponse;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.player.PlayerMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

public class CategoryMapperTest {
    @MockitoBean
    private PlayerMapper playerMapper;

    private final CategoryMapper categoryMapper = Mappers.getMapper(CategoryMapper.class);

    // Mappers.getMapper doesn't inject the mappers this one uses, so the category mapping is wired in by hand.
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(categoryMapper, "categoryLiteMapper", Mappers.getMapper(CategoryLiteMapper.class));
    }

    @Test
    void toResponse_mapsAllFields() {
        CategoryResponse response = categoryMapper.toResponse(CategoryTestBuilder.aCategory().build());

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.name()).isEqualTo("Men's Singles");
        assertThat(response.doubles()).isFalse();
        assertThat(response.tournament()).isNotNull();
        assertThat(response.tournament().id()).isEqualTo(10L);
        assertThat(response.tournament().name()).isEqualTo("Test Tournament");
    }

    @Test
    void toResponseLite_mapsAllFields() {
        CategoryResponseLite response = categoryMapper.toResponseLite(CategoryTestBuilder.aCategory().build());

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.name()).isEqualTo("Men's Singles");
        assertThat(response.doubles()).isFalse();
    }
}
