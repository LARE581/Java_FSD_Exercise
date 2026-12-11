package com.approval.workflow.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter 
@Setter 
@ToString 
@NoArgsConstructor 
@AllArgsConstructor 
public class user {

    private Integer id;
    private String firstname;
    private String lastName;
    private String email ;
    private String password;

}
