-- V302: normalize identity.user.status values to the JPA UserStatus enum spelling.
UPDATE identity."user"
SET status = UPPER(status)
WHERE status <> UPPER(status);
