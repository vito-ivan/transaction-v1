package com.idm.transaction.infrastructure.out.persistence.r2dbc.row;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Table(name = "transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionEntity implements Persistable<UUID> {

    @Id
    @Column("transaction_id")
    private UUID transactionId;

    @Column("account_id")
    private UUID accountId;

    @Column("source_account_id")
    private UUID sourceAccountId;

    @Column("destination_account_id")
    private UUID destinationAccountId;

    @Column("transaction_type")
    private TransactionType transactionType;

    @Column("amount")
    private BigDecimal amount;

    @Column("currency")
    private Currency currency;

    @Column("description")
    private String description;

    @Column("status")
    private TransactionStatus status;

    @Column("created_at")
    private LocalDateTime createdAt;

    @Transient
    private boolean newRecord;

    @Override
    public UUID getId() {
        return accountId;
    }

    @Override
    public boolean isNew() {
        return newRecord;
    }
}