package com.grandy.web.domain;

import org.babyfish.jimmer.sql.*;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;

/**
 * 检验方案检验项明细表对象 mes_inspect_template_item
 */
@Entity
@Table(name = "mes_inspect_template_item")
public interface MesInspectTemplateItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    long id();

    @ManyToOne
    @OnDissociate(DissociateAction.DELETE)
    @JoinColumn(name = "template_id")
    MesInspectTemplate template();

    String itemName();

    @Nullable
    String inspectMethod();

    @Nullable
    String standardValue();

    @Nullable
    BigDecimal lowerLimit();

    @Nullable
    BigDecimal upperLimit();

    @Nullable
    String unit();

    @Default("1")
    int itemOrder();
}
