package org.example.hw2.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("users")
public class User {
    private String id;
    private String username;
    private String passwordHash;
    private String name;
    private String role;
}
