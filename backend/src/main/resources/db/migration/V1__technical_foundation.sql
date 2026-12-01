CREATE TABLE system_metadata (
    metadata_key VARCHAR(64) PRIMARY KEY,
    metadata_value VARCHAR(255) NOT NULL
);

INSERT INTO system_metadata (metadata_key, metadata_value) VALUES ('schema', 'foundation');
