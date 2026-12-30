CREATE TABLE chat_messages (
    id UUID PRIMARY KEY,
    username VARCHAR(80) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
