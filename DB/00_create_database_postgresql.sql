SELECT 'CREATE DATABASE massage_reservation WITH ENCODING = ''UTF8'''
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_database
    WHERE datname = 'massage_reservation'
)\gexec

ALTER DATABASE massage_reservation SET timezone TO 'America/Mexico_City';
ALTER DATABASE massage_reservation SET datestyle TO 'ISO, MDY';
