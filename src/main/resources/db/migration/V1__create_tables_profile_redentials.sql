CREATE TABLE credentials
(
    credential_id  UUID NOT NULL,
    profile_id     UUID,
    type           VARCHAR(255),
    issuer         VARCHAR(255),
    license_number VARCHAR(255),
    expiry_date    date,
    status         VARCHAR(255),
    created_at     TIMESTAMP WITHOUT TIME ZONE,
    CONSTRAINT pk_credentials PRIMARY KEY (credential_id)
);

CREATE TABLE profiles
(
    profile_id   UUID NOT NULL,
    user_id      UUID,
    display_name VARCHAR(255),
    type         VARCHAR(255),
    created_at   TIMESTAMP WITHOUT TIME ZONE,
    version      BIGINT,
    CONSTRAINT pk_profiles PRIMARY KEY (profile_id)
);