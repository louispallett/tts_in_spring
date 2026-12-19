package com.example.tts_in_spring.category;

import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.dto.CategoryHostResponse;
import com.example.tts_in_spring.category.dto.CategoryResponse;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.player.PlayerMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {PlayerMapper.class})
public interface CategoryMapper {
    // name is the display name of the type (e.g. "Men's Singles"), via map(Type) below
    @Mapping(target = "name", source = "categoryType")
    @Mapping(target = "eligibility", source = "categoryType.eligibility")
    CategoryResponse toResponse(Category category);

    @Mapping(target = "name", source = "categoryType")
    @Mapping(target = "eligibility", source = "categoryType.eligibility")
    CategoryHostResponse toHostResponse(Category category);

    @Mapping(target = "name", source = "categoryType")
    @Mapping(target = "eligibility", source = "categoryType.eligibility")
    CategoryResponseLite toResponseLite(Category category);

    default String map(CategoryType categoryType) {
        return categoryType == null ? null : categoryType.getDisplayName();
    }

    @Mapping(target = "id", ignore = true)
    Category toEntity(CategoryRequest request);
}
