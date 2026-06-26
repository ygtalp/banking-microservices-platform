-- Create SEPA Service Database
CREATE DATABASE banking_sepa;

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE banking_sepa TO postgres;

-- Connect to the database
\c banking_sepa;

-- Create schema
CREATE SCHEMA IF NOT EXISTS public;

-- Grant schema privileges
GRANT ALL ON SCHEMA public TO postgres;
