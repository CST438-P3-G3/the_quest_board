--Create household table
CREATE TABLE household (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_by_user_id UUID NOT NULL
);