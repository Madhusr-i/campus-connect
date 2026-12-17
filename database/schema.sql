-- ==============================================================================
-- CampusConnect - Smart Student Placement & Recruitment Management System
-- MySQL 8+ / 26+ Relational Database Schema
-- ==============================================================================

CREATE DATABASE IF NOT EXISTS campusconnect
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE campusconnect;

-- 1. USERS
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(80) NOT NULL,
    username VARCHAR(60) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'COMPANY', 'ADMIN'))
) ENGINE=InnoDB;

CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_active ON users(active);

-- 2. EMAIL OTP (Stores hashed OTPs only - never plain text)
CREATE TABLE IF NOT EXISTS email_otp (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(150) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    purpose VARCHAR(40) NOT NULL DEFAULT 'REGISTRATION',
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    attempts INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE INDEX idx_email_otp_lookup ON email_otp(email, purpose, used);
CREATE INDEX idx_email_otp_expires ON email_otp(expires_at);

-- 3. STUDENT PROFILES
CREATE TABLE IF NOT EXISTS student_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    phone VARCHAR(30),
    bio TEXT,
    college_name VARCHAR(160),
    degree VARCHAR(100),
    branch VARCHAR(100),
    graduation_year INT,
    cgpa DECIMAL(4,2) DEFAULT 0.00,
    has_experience BOOLEAN NOT NULL DEFAULT FALSE,
    years_of_experience DECIMAL(4,1) NOT NULL DEFAULT 0.0,
    previous_job_title VARCHAR(120),
    previous_company VARCHAR(120),
    experience_summary TEXT,
    linkedin_url VARCHAR(255),
    github_url VARCHAR(255),
    portfolio_url VARCHAR(255),
    profile_photo_path VARCHAR(255),
    profile_photo_name VARCHAR(255),
    profile_completion INT NOT NULL DEFAULT 0,
    placement_readiness_score INT NOT NULL DEFAULT 0,
    resume_score INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_student_user UNIQUE (user_id),
    CONSTRAINT fk_student_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_student_cgpa CHECK (cgpa >= 0.00 AND cgpa <= 10.00)
) ENGINE=InnoDB;

CREATE INDEX idx_student_cgpa ON student_profiles(cgpa);

-- 4. SKILLS
CREATE TABLE IF NOT EXISTS skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    normalized_name VARCHAR(80) NOT NULL,
    category VARCHAR(60) DEFAULT 'TECHNICAL',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_skills_name UNIQUE (name),
    CONSTRAINT uk_skills_normalized UNIQUE (normalized_name)
) ENGINE=InnoDB;

-- 5. STUDENT SKILLS
CREATE TABLE IF NOT EXISTS student_skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_profile_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    proficiency VARCHAR(30) NOT NULL DEFAULT 'INTERMEDIATE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_student_skill UNIQUE (student_profile_id, skill_id),
    CONSTRAINT fk_student_skills_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_student_skills_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. CERTIFICATES
CREATE TABLE IF NOT EXISTS certificates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_profile_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    issuing_organization VARCHAR(150) NOT NULL,
    issue_date DATE,
    credential_id VARCHAR(120),
    credential_url VARCHAR(255),
    file_path VARCHAR(255),
    file_name VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_certificates_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_certificates_student ON certificates(student_profile_id);

-- 7. RESUMES
CREATE TABLE IF NOT EXISTS resumes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_profile_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    stored_file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT TRUE,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resumes_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_resumes_student ON resumes(student_profile_id, is_primary);

-- 8. COMPANY PROFILES
CREATE TABLE IF NOT EXISTS company_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    company_name VARCHAR(160) NOT NULL,
    industry VARCHAR(100),
    description TEXT,
    website VARCHAR(255),
    location VARCHAR(150),
    contact_email VARCHAR(150),
    contact_phone VARCHAR(30),
    logo_path VARCHAR(255),
    logo_name VARCHAR(255),
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    verification_notes VARCHAR(500),
    verified_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_company_user UNIQUE (user_id),
    CONSTRAINT fk_company_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_company_verification CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'))
) ENGINE=InnoDB;

CREATE INDEX idx_company_verification ON company_profiles(verification_status);

-- 9. JOBS
CREATE TABLE IF NOT EXISTS jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_profile_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    role_name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    required_skills VARCHAR(1000) NOT NULL,
    salary_package VARCHAR(100),
    location VARCHAR(150) NOT NULL,
    job_type VARCHAR(40) NOT NULL DEFAULT 'FULL_TIME',
    eligibility_criteria TEXT,
    min_cgpa DECIMAL(4,2) NOT NULL DEFAULT 0.00,
    min_experience_years DECIMAL(4,1) NOT NULL DEFAULT 0.0,
    experience_required BOOLEAN NOT NULL DEFAULT FALSE,
    application_deadline DATE,
    openings_count INT NOT NULL DEFAULT 1,
    approval_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    admin_remarks VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_jobs_company FOREIGN KEY (company_profile_id) REFERENCES company_profiles(id) ON DELETE CASCADE,
    CONSTRAINT chk_jobs_approval CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED', 'FLAGGED'))
) ENGINE=InnoDB;

CREATE INDEX idx_jobs_approval_active ON jobs(approval_status, is_active);
CREATE INDEX idx_jobs_company ON jobs(company_profile_id);
CREATE INDEX idx_jobs_location ON jobs(location);
CREATE INDEX idx_jobs_role ON jobs(role_name);

-- 10. JOB APPLICATIONS
CREATE TABLE IF NOT EXISTS job_applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    student_profile_id BIGINT NOT NULL,
    resume_id BIGINT NULL,
    cover_note TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'APPLIED',
    match_percentage INT NOT NULL DEFAULT 0,
    match_explanation TEXT,
    recruiter_notes TEXT,
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_application_job_student UNIQUE (job_id, student_profile_id),
    CONSTRAINT fk_app_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_resume FOREIGN KEY (resume_id) REFERENCES resumes(id) ON DELETE SET NULL,
    CONSTRAINT chk_app_status CHECK (status IN ('APPLIED', 'SHORTLISTED', 'ACCEPTED', 'REJECTED', 'DECLINED'))
) ENGINE=InnoDB;

CREATE INDEX idx_app_student ON job_applications(student_profile_id);
CREATE INDEX idx_app_job_status ON job_applications(job_id, status);

-- 11. APPLICATION STATUS HISTORY
CREATE TABLE IF NOT EXISTS application_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id BIGINT NOT NULL,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_by_user_id BIGINT NULL,
    remarks VARCHAR(500),
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_app FOREIGN KEY (application_id) REFERENCES job_applications(id) ON DELETE CASCADE,
    CONSTRAINT fk_history_user FOREIGN KEY (changed_by_user_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE INDEX idx_history_app ON application_status_history(application_id, changed_at);

-- 12. BOOKMARKS
CREATE TABLE IF NOT EXISTS bookmarks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_profile_id BIGINT NOT NULL,
    job_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_bookmark UNIQUE (student_profile_id, job_id),
    CONSTRAINT fk_bookmark_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_bookmark_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 13. FOLLOWED COMPANIES
CREATE TABLE IF NOT EXISTS followed_companies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_profile_id BIGINT NOT NULL,
    company_profile_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_followed_company UNIQUE (student_profile_id, company_profile_id),
    CONSTRAINT fk_follow_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_follow_company FOREIGN KEY (company_profile_id) REFERENCES company_profiles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 14. NOTIFICATIONS
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(40) NOT NULL DEFAULT 'SYSTEM',
    reference_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_notifications_user_read ON notifications(user_id, is_read, created_at);

-- 15. FEEDBACK
CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    subject VARCHAR(160) NOT NULL,
    category VARCHAR(60) NOT NULL DEFAULT 'GENERAL',
    message TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    admin_response TEXT,
    responded_by_user_id BIGINT NULL,
    responded_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_feedback_responder FOREIGN KEY (responded_by_user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_feedback_status CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED'))
) ENGINE=InnoDB;

CREATE INDEX idx_feedback_status ON feedback(status, created_at);

-- 16. INTERVIEW SCHEDULES
CREATE TABLE IF NOT EXISTS interview_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    application_id BIGINT NULL,
    company_profile_id BIGINT NOT NULL,
    student_profile_id BIGINT NULL,
    title VARCHAR(160) NOT NULL,
    drive_type VARCHAR(40) NOT NULL DEFAULT 'TECHNICAL_INTERVIEW',
    scheduled_at TIMESTAMP NOT NULL,
    mode VARCHAR(30) NOT NULL DEFAULT 'ONLINE',
    location_or_link VARCHAR(255) NOT NULL,
    instructions TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_interview_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE,
    CONSTRAINT fk_interview_app FOREIGN KEY (application_id) REFERENCES job_applications(id) ON DELETE CASCADE,
    CONSTRAINT fk_interview_company FOREIGN KEY (company_profile_id) REFERENCES company_profiles(id) ON DELETE CASCADE,
    CONSTRAINT fk_interview_student FOREIGN KEY (student_profile_id) REFERENCES student_profiles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_interview_student ON interview_schedules(student_profile_id, scheduled_at);
CREATE INDEX idx_interview_company ON interview_schedules(company_profile_id, scheduled_at);
