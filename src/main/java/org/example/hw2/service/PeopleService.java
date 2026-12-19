package org.example.hw2.service;

import lombok.RequiredArgsConstructor;
import org.example.hw2.Mapper.UserMapper;
import org.example.hw2.common.BusinessException;
import org.example.hw2.common.CurrentUser;
import org.example.hw2.common.PersonVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PeopleService {
    private final UserMapper userMapper;

    public List<PersonVO> getPeople(String role) {
        if (!"teacher".equals(role) && !"student".equals(role)) {
            throw new BusinessException(400, "角色必须是 teacher 或 student");
        }
        return userMapper.findByRole(role);
    }

    public PersonVO requirePerson(String id, String role) {
        CurrentUser user = userMapper.findCurrentUser(id);
        if (user == null || !user.role().equals(role)) {
            throw new BusinessException(400, "人员不存在或角色不匹配");
        }
        return new PersonVO(user.id(), user.name());
    }
}
