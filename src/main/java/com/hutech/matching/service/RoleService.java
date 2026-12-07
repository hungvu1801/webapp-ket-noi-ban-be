package com.hutech.matching.service;

import com.hutech.matching.exception.BusinessException;
import com.hutech.matching.exception.ResourceNotFoundException;
import com.hutech.matching.model.Role;
import com.hutech.matching.repository.RoleRepository;
import com.hutech.matching.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService implements IRoleService {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    public Role getByName(String name) {
        return roleRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find role " + name));
    }

    @Override
    @Transactional
    public void deleteRole(Integer id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Can not find role id = " + id));
        long used = userRepository.countByRole_Id(id);
        if (used > 0) {
            throw new BusinessException("Can not delete role \"" + role.getName()
                    + "\" because there are " + used + " people referenced (foreign key role_id).");
        }
        roleRepository.deleteById(id);
    }
}
