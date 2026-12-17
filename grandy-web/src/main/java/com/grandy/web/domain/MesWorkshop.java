package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.util.List;

/**
 * 生产车间表对象 mes_workshop
 */
@Entity
@Table(name = "mes_workshop")
public interface MesWorkshop extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @Key
    String workshopCode();

    String workshopName();

    @Nullable
    String managerName();

    @Nullable
    String location();

    @Default("1")
    int status();

    @Default("0")
    @LogicalDeleted("2")
    int delFlag();

    @OneToMany(mappedBy = "workshop")
    List<MesWorkstation> workstations();
}
