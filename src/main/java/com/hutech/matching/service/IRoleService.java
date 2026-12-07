package com.hutech.matching.service;

import com.hutech.matching.model.Role;

public interface IRoleService {
    Role getByName(String name);
    void deleteRole(Integer id);
}
