package com.hustleboardai.dto;

import com.hustleboardai.model.Provider;

import lombok.Data;

@Data
public class UserDto {
    private String id;
    private String name;
    private String email;
    private Provider provider;
    public UserDto(String id, String name, String email, Provider provider) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.provider = provider;
    }
}