package com.example.tts_in_spring.banner;

import com.example.tts_in_spring.banner.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel =  "spring")
public interface BannerMapper {
    BannerResponse toResponse(Banner banner);

    BannerResponseLite toResponseLite(Banner banner);

    @Mapping(target = "id", ignore = true)
    Banner toEntity(BannerRequest request);

    void updateEntity(BannerUpdateRecord request, @MappingTarget Banner banner);

    void updateEntityNoFile(BannerUpdateRequest request, @MappingTarget Banner banner);
}
