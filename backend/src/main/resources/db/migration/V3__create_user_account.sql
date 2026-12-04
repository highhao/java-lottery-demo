CREATE TABLE user_account (
    username VARCHAR(80) PRIMARY KEY,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE guest_access (
    token_hash VARCHAR(64) PRIMARY KEY,
    principal VARCHAR(80) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE SEQUENCE campaign_id_seq START WITH 1000;
CREATE UNIQUE INDEX uq_campaign_owner_name ON campaign(owner_username, name);
