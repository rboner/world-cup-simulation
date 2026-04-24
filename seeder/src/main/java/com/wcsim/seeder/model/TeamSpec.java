package com.wcsim.seeder.model;

import java.util.List;

public record TeamSpec(
        String code,
        String name,
        String confederation,
        List<String> fifaNationStrings
) {}
