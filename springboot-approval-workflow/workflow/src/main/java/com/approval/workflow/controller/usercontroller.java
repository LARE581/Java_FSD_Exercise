package com.approval.workflow.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController 
@RequestMapping("api/users")
public class usercontroller {
    
    @GetMapping('/health')
    public String getHealth()
    {
        return "server is running"
    }
}
