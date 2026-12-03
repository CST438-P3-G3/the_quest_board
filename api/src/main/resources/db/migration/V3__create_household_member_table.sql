-- Create household_member table
CREATE TABLE household_member (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL,
    user_id UUID NOT NULL,

    CONSTRAINT fk_household_member_household
        FOREIGN KEY (household_id)
        REFERENCES household(id),

    CONSTRAINT fk_household_member_user
        FOREIGN KEY (user_id)
        REFERENCES app_user(id),

    CONSTRAINT uq_household_member
        UNIQUE (household_id, user_id)
);