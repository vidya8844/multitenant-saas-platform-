-- Tenants table (each company/org using our SaaS)
CREATE TABLE tenants (
                         id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                         name VARCHAR(100) NOT NULL,
                         slug VARCHAR(50) NOT NULL UNIQUE,
                         schema_name VARCHAR(50) NOT NULL UNIQUE,
                         plan VARCHAR(20) NOT NULL DEFAULT 'FREE',
                         active BOOLEAN NOT NULL DEFAULT true,
                         created_at TIMESTAMP NOT NULL DEFAULT now(),
                         updated_at TIMESTAMP NOT NULL DEFAULT now()
);

-- Users table
CREATE TABLE users (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       tenant_id UUID NOT NULL REFERENCES tenants(id),
                       email VARCHAR(150) NOT NULL,
                       password VARCHAR(255) NOT NULL,
                       first_name VARCHAR(80),
                       last_name VARCHAR(80),
                       role VARCHAR(30) NOT NULL DEFAULT 'MEMBER',
                       active BOOLEAN NOT NULL DEFAULT true,
                       created_at TIMESTAMP NOT NULL DEFAULT now(),
                       updated_at TIMESTAMP NOT NULL DEFAULT now(),
                       UNIQUE(tenant_id, email)
);

-- Refresh tokens table
CREATE TABLE refresh_tokens (
                                id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                user_id UUID NOT NULL REFERENCES users(id),
                                token VARCHAR(512) NOT NULL UNIQUE,
                                expires_at TIMESTAMP NOT NULL,
                                created_at TIMESTAMP NOT NULL DEFAULT now()
);

-- Audit logs table (will be populated via Kafka later)
CREATE TABLE audit_logs (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            tenant_id UUID NOT NULL REFERENCES tenants(id),
                            user_id UUID,
                            action VARCHAR(100) NOT NULL,
                            entity_type VARCHAR(80),
                            entity_id VARCHAR(80),
                            details TEXT,
                            created_at TIMESTAMP NOT NULL DEFAULT now()
);

-- Indexes for performance
CREATE INDEX idx_users_tenant_id ON users(tenant_id);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_audit_logs_tenant_id ON audit_logs(tenant_id);

-- Seed: one default tenant + super admin for testing
INSERT INTO tenants (id, name, slug, schema_name, plan)
VALUES ('00000000-0000-0000-0000-000000000001', 'Acme Corp', 'acme', 'acme', 'PRO');

-- Password is: Admin@123 (bcrypt encoded)
INSERT INTO users (id, tenant_id, email, password, first_name, last_name, role)
VALUES (
           '00000000-0000-0000-0000-000000000002',
           '00000000-0000-0000-0000-000000000001',
           'admin@acme.com',
           '$2a$12$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
           'Super', 'Admin', 'SUPER_ADMIN'
       );