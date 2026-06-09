-- JPA entity allows length 30; generator produces up to ~28 chars (BK-yyyyMMdd-HHmmss-XXXXXX).
ALTER TABLE lichdats
    ALTER COLUMN lichdat_code TYPE VARCHAR(30);
