package com.grandy.web.resolver;

import com.grandy.web.domain.MenuTable;
import com.grandy.web.domain.UserTable;
import com.grandy.web.domain.UserTableEx;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.TransientResolver;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class UserMenuResolver implements TransientResolver<Long, List<Long>> {

    private final JSqlClient sqlClient;

    @Override
    public Map<Long, List<Long>> resolve(Collection<Long> ids) {
        UserTable table = UserTable.$;
        UserTableEx user = UserTableEx.$;

        Map<Long, List<Long>> userMenuIds = new HashMap<>();

        var role = user.asTableEx().roles();
        var menu = role.menus();

        var rows = sqlClient.createQuery(table)
                .where(user.id().in(ids))
                .where(role.status().eq("1"))
                .where(menu.status().eq("1"))
                .select(
                        user.id(),
                        menu.id())
                .execute();

        for (var row : rows) {
            Long userId = row.get_1();
            Long menuId = row.get_2();
            if (menuId != null) {
                userMenuIds.computeIfAbsent(userId, _ -> new ArrayList<>()).add(menuId);
            }
        }

        // Deduplicate menu IDs for each user
        for (var entry : userMenuIds.entrySet()) {
            List<Long> menuIds = entry.getValue();
            Set<Long> uniqueMenuIds = new LinkedHashSet<>(menuIds);
            entry.setValue(new ArrayList<>(uniqueMenuIds));
        }

        return userMenuIds;
    }
}
