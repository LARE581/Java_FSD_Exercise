package com.approval.workflow.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class userdto {
    @NotBlank(message = "first name is required")
    @size(max=50,message="first name must not exceed 50 character")
    private String lastName;

    @NotBlank (message = "Email is required")
    @Email(message="Enter a valid email")
    private String email;

    @NotBlank(message="password is required")
    @Pattern(regexp="^[0-9]{6}$",message="password must have 6  dogit number")
    private String password;
}
