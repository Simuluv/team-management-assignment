package org.example.hw2.controller;

import lombok.RequiredArgsConstructor;
import org.example.hw2.common.PersonVO;
import org.example.hw2.service.PeopleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PeopleController {
    private final PeopleService peopleService;

    @GetMapping("/api/people")
    public List<PersonVO> getPeople(@RequestParam(required = false) String role) {
        return peopleService.getPeople(role);
    }
}
