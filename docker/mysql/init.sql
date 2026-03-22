-- Database initialization for file-uploader microservice
-- This script runs automatically on first MySQL container startup

CREATE DATABASE IF NOT EXISTS fileuploader CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE fileuploader;

-- Grant privileges to the application user
GRANT ALL PRIVILEGES ON fileuploader.* TO 'appuser'@'%';
FLUSH PRIVILEGES;
