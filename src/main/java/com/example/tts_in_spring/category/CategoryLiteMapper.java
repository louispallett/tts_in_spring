package com.example.tts_in_spring.category;

import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// The one Category -> CategoryResponseLite mapping, for every mapper that nests a category (players, teams, matches).
// Kept separate from CategoryMapper, which uses PlayerMapper: PlayerMapper using CategoryMapper back would make the two
// depend on each other and stop the app starting. Without it, MapStruct generates its own mapping in each mapper,
// leaving name and eligibility null.
@Mapper(componentModel = "spring")
public interface CategoryLiteMapper {
    // name is the display name of the type (e.g. "Men's Singles"), via map(CategoryType) below
    @Mapping(target = "name", source = "categoryType")
    @Mapping(target = "eligibility", source = "categoryType.eligibility")
    CategoryResponseLite toResponseLite(Category category);

    default String map(CategoryType categoryType) {
        return categoryType == null ? null : categoryType.getDisplayName();
    }
}
