package org.example.hw2.service;

import org.example.hw2.common.PersonVO;

import java.util.List;

public interface PeopleService {
    public List<PersonVO> getPeople(String role);

    public PersonVO requirePerson(String id, String role);
}
