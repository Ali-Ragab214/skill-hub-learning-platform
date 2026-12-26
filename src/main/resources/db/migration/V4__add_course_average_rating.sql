-- V4__add_course_average_rating.sql
-- The prod profile builds the schema from these migrations alone (ddl-auto=none), so every
-- column the entities map has to exist here. Course.averageRating was missing, which made
-- every course query fail with "column c1_0.average_rating does not exist" on a database
-- created by Flyway.
ALTER TABLE courses
    ADD COLUMN IF NOT EXISTS average_rating DOUBLE PRECISION NOT NULL DEFAULT 0.0;
