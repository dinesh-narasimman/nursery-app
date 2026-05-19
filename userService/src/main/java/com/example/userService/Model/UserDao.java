package com.example.userService.Model;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Data;

@Data
public class UserDao {

    private Long userId;
    private String username;
    private String password;


}
