package com.grandy.web.runner;

import com.grandy.web.domain.Role;
import com.grandy.web.domain.RoleFetcher;
import com.grandy.web.domain.RoleTable;
import com.grandy.web.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.JSqlClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RolePermsCacheRunner implements CommandLineRunner {

    private final RoleService roleService;
    private final JSqlClient sqlClient;

    @Override
    public void run(String... args) throws Exception {
        RoleTable table = RoleTable.$;
        List<Role> roles = sqlClient.createQuery(table)
                .select(table.fetch(RoleFetcher.$.roleKey()))
                .execute();

        for (Role role : roles) {
            roleService.refreshRolePerms(role.id());
        }
    }
}
