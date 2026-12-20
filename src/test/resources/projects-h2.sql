CREATE TABLE projects (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    description VARCHAR(500) NOT NULL,
    leader_id VARCHAR(50) NOT NULL REFERENCES users(id),
    status VARCHAR(10) DEFAULT 'open' NOT NULL
);

CREATE TABLE stages (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(30) NOT NULL,
    description VARCHAR(300) NOT NULL,
    project_id VARCHAR(50) NOT NULL REFERENCES projects(id),
    created_by VARCHAR(50) NOT NULL REFERENCES users(id),
    student_leader_id VARCHAR(50) REFERENCES users(id),
    status VARCHAR(10) DEFAULT 'open' NOT NULL
);
