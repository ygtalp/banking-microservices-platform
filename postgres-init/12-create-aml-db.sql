-- Create AML Service Database
CREATE DATABASE banking_aml;

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE banking_aml TO postgres;

-- Connect to the database
\c banking_aml;

-- Create schema
CREATE SCHEMA IF NOT EXISTS public;

-- Grant schema privileges
GRANT ALL ON SCHEMA public TO postgres;
