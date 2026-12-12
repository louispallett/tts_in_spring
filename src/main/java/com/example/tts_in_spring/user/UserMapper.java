package com.example.tts_in_spring.user;

import com.example.tts_in_spring.tournament.TournamentMapper;
import com.example.tts_in_spring.user.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel =  "spring", uses = {TournamentMapper.class})
public interface UserMapper {
    UserResponse toResponse(User user);

    UserResponseLite toResponseLite(User user);

    // role is always ignored: it must never be settable from a request body
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "role", ignore = true)
    User toEntity(UserRequest userRequest);

    @Mapping(target = "role", ignore = true)
    void updateEntity(UserUpdateRequest request, @MappingTarget User user);

    @Mapping(target = "role", ignore = true)
    void updateEmailPreferencesEntity(UserEmailPreferencesRequest request, @MappingTarget User user);
}
