package com.common.common_module.model;

import com.common.common_module.enums.UserStatus;
import com.common.common_module.enums.UserType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDto {
    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String mobile;
    private UserType type;
    private UserStatus status;
}
