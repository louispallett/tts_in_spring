package com.example.tts_in_spring.category;

import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.dto.CategoryResponse;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.player.PlayerMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {PlayerMapper.class})
public interface CategoryMapper {
    @Mapping(target = "eligibility", source = "name.eligibility")
    CategoryResponse toResponse(Category category);

    @Mapping(target = "eligibility", source = "name.eligibility")
    CategoryResponseLite toResponseLite(Category category);

    default String map(Type type) {
        return type == null ? null : type.getDisplayName();
    }

    @Mapping(target = "id", ignore = true)
    Category toEntity(CategoryRequest request);
}
