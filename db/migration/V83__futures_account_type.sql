ALTER TABLE account
    DROP CHECK ck_account_type,
    ADD CONSTRAINT ck_account_type CHECK (type IN
        ('STOCK','CASH','WEALTH','CRYPTO','METAL','PROPERTY','LOAN','OTHER','INSURANCE','FUND','FUTURES'));

ALTER TABLE account_template
    DROP CHECK ck_account_template_type,
    ADD CONSTRAINT ck_account_template_type CHECK (type IN
        ('STOCK','CASH','WEALTH','CRYPTO','METAL','PROPERTY','LOAN','OTHER','INSURANCE','FUND','FUTURES'));

UPDATE product_category SET applicable_types = 'OTHER,FUTURES' WHERE code = 'FUTURES';
