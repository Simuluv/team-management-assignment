package org.example.hw2.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.example.hw2.entity.User;

import java.util.List;

public interface UserMapper extends BaseMapper<User> {

    @Select("SELECT id, name, role, password_hash FROM users WHERE username = #{username}")
    User findByUsername(String username);

    @Select("SELECT id, name, role FROM users WHERE id = #{id}")
    CurrentUser findCurrentUser(String id);

    @Select("SELECT id, name FROM users WHERE role = #{role} ORDER BY id")
    List<PersonVO> findByRole(String role);
}
