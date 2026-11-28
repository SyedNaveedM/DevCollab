-- ddl-auto: update never widens existing columns, so existing databases are widened here to match the entities.
ALTER TABLE tasks ALTER COLUMN title TYPE VARCHAR(500);
ALTER TABLE activity_logs ALTER COLUMN entity_name TYPE TEXT;

-- Seed data for DevCollab
-- Passwords are BCrypt-encoded version of "password123"

INSERT INTO users (email, password, name, role, bio, created_at, updated_at)
SELECT 'admin@devcollab.io', '$2a$12$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Admin User', 'ADMIN', 'Platform administrator', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin@devcollab.io');

INSERT INTO users (email, password, name, role, bio, created_at, updated_at)
SELECT 'alice@devcollab.io', '$2a$12$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Alice Johnson', 'MEMBER', 'Full-stack developer passionate about clean code', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'alice@devcollab.io');

INSERT INTO users (email, password, name, role, bio, created_at, updated_at)
SELECT 'bob@devcollab.io', '$2a$12$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Bob Smith', 'MEMBER', 'Backend engineer specializing in distributed systems', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'bob@devcollab.io');

INSERT INTO users (email, password, name, role, bio, created_at, updated_at)
SELECT 'carol@devcollab.io', '$2a$12$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'Carol White', 'MEMBER', 'UI/UX designer who codes', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'carol@devcollab.io');

-- Projects
INSERT INTO projects (name, description, status, owner_id, created_at, updated_at)
SELECT 'E-Commerce Platform', 'A modern e-commerce platform with React frontend and Spring Boot backend. Features include product catalog, cart, checkout, and order management.', 'ACTIVE',
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'E-Commerce Platform');

INSERT INTO projects (name, description, status, owner_id, created_at, updated_at)
SELECT 'DevCollab Mobile App', 'React Native mobile companion app for DevCollab. Supports push notifications, task updates, and offline mode.', 'ACTIVE',
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'DevCollab Mobile App');

INSERT INTO projects (name, description, status, owner_id, created_at, updated_at)
SELECT 'Analytics Dashboard', 'Real-time analytics dashboard using D3.js and WebSockets. Tracks user behavior, performance metrics, and business KPIs.', 'ACTIVE',
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM projects WHERE name = 'Analytics Dashboard');

-- Project Members
INSERT INTO project_members (user_id, project_id, role, joined_at)
SELECT (SELECT id FROM users WHERE email = 'alice@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), 'OWNER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM project_members
    WHERE user_id = (SELECT id FROM users WHERE email = 'alice@devcollab.io')
    AND project_id = (SELECT id FROM projects WHERE name = 'E-Commerce Platform')
);

INSERT INTO project_members (user_id, project_id, role, joined_at)
SELECT (SELECT id FROM users WHERE email = 'bob@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), 'MEMBER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM project_members
    WHERE user_id = (SELECT id FROM users WHERE email = 'bob@devcollab.io')
    AND project_id = (SELECT id FROM projects WHERE name = 'E-Commerce Platform')
);

INSERT INTO project_members (user_id, project_id, role, joined_at)
SELECT (SELECT id FROM users WHERE email = 'carol@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), 'MEMBER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM project_members
    WHERE user_id = (SELECT id FROM users WHERE email = 'carol@devcollab.io')
    AND project_id = (SELECT id FROM projects WHERE name = 'E-Commerce Platform')
);

INSERT INTO project_members (user_id, project_id, role, joined_at)
SELECT (SELECT id FROM users WHERE email = 'bob@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'DevCollab Mobile App'), 'OWNER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM project_members
    WHERE user_id = (SELECT id FROM users WHERE email = 'bob@devcollab.io')
    AND project_id = (SELECT id FROM projects WHERE name = 'DevCollab Mobile App')
);

INSERT INTO project_members (user_id, project_id, role, joined_at)
SELECT (SELECT id FROM users WHERE email = 'alice@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'DevCollab Mobile App'), 'MEMBER', NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM project_members
    WHERE user_id = (SELECT id FROM users WHERE email = 'alice@devcollab.io')
    AND project_id = (SELECT id FROM projects WHERE name = 'DevCollab Mobile App')
);

-- Tasks for E-Commerce Platform
INSERT INTO tasks (title, description, status, priority, position_order, project_id, reporter_id, created_at, updated_at)
SELECT 'Design product catalog UI', 'Create wireframes and implement the product catalog page with filtering, sorting, and search capabilities.', 'DONE', 'HIGH', 1,
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'),
       (SELECT id FROM users WHERE email = 'carol@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Design product catalog UI');

INSERT INTO tasks (title, description, status, priority, position_order, project_id, assignee_id, reporter_id, created_at, updated_at)
SELECT 'Implement shopping cart API', 'Build REST APIs for cart management: add/remove items, update quantities, apply coupons.', 'IN_PROGRESS', 'HIGH', 2,
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Implement shopping cart API');

INSERT INTO tasks (title, description, status, priority, position_order, project_id, assignee_id, reporter_id, created_at, updated_at)
SELECT 'Integrate Stripe payment gateway', 'Implement secure payment processing using Stripe. Support credit cards, PayPal, and crypto payments.', 'TODO', 'URGENT', 3,
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Integrate Stripe payment gateway');

INSERT INTO tasks (title, description, status, priority, position_order, project_id, assignee_id, reporter_id, created_at, updated_at)
SELECT 'Set up order tracking system', 'Real-time order tracking with email notifications and SMS alerts using Twilio.', 'TODO', 'MEDIUM', 4,
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Set up order tracking system');

INSERT INTO tasks (title, description, status, priority, position_order, project_id, reporter_id, created_at, updated_at)
SELECT 'Write API documentation', 'Create comprehensive API docs using OpenAPI 3.0 with Swagger UI for all endpoints.', 'IN_REVIEW', 'LOW', 5,
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Write API documentation');

-- Tasks for Mobile App
INSERT INTO tasks (title, description, status, priority, position_order, project_id, assignee_id, reporter_id, created_at, updated_at)
SELECT 'Set up React Native project', 'Initialize the project with Expo, configure navigation, state management, and CI/CD.', 'DONE', 'HIGH', 1,
       (SELECT id FROM projects WHERE name = 'DevCollab Mobile App'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Set up React Native project');

INSERT INTO tasks (title, description, status, priority, position_order, project_id, assignee_id, reporter_id, created_at, updated_at)
SELECT 'Implement push notifications', 'Integrate Firebase Cloud Messaging for real-time push notifications on iOS and Android.', 'IN_PROGRESS', 'HIGH', 2,
       (SELECT id FROM projects WHERE name = 'DevCollab Mobile App'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Implement push notifications');

INSERT INTO tasks (title, description, status, priority, position_order, project_id, reporter_id, created_at, updated_at)
SELECT 'Design offline sync mechanism', 'Implement offline-first data sync using local SQLite and background sync when connectivity is restored.', 'TODO', 'MEDIUM', 3,
       (SELECT id FROM projects WHERE name = 'DevCollab Mobile App'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Design offline sync mechanism');

-- Comments
INSERT INTO comments (content, task_id, author_id, created_at, updated_at)
SELECT 'Great work on the initial design! The filter panel looks clean. Can we add a price range slider?',
       (SELECT id FROM tasks WHERE title = 'Design product catalog UI'),
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM comments
    WHERE task_id = (SELECT id FROM tasks WHERE title = 'Design product catalog UI')
    AND author_id = (SELECT id FROM users WHERE email = 'alice@devcollab.io')
);

INSERT INTO comments (content, task_id, author_id, created_at, updated_at)
SELECT 'Added the price range slider. Also included category multi-select. UI is now responsive for mobile too.',
       (SELECT id FROM tasks WHERE title = 'Design product catalog UI'),
       (SELECT id FROM users WHERE email = 'carol@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM comments
    WHERE task_id = (SELECT id FROM tasks WHERE title = 'Design product catalog UI')
    AND author_id = (SELECT id FROM users WHERE email = 'carol@devcollab.io')
);

INSERT INTO comments (content, task_id, author_id, created_at, updated_at)
SELECT 'Cart API endpoints are ready for testing. I also added a session-based cart for unauthenticated users.',
       (SELECT id FROM tasks WHERE title = 'Implement shopping cart API'),
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'), NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM comments
    WHERE task_id = (SELECT id FROM tasks WHERE title = 'Implement shopping cart API')
    AND author_id = (SELECT id FROM users WHERE email = 'bob@devcollab.io')
);

-- Activity Logs
INSERT INTO activity_logs (action, entity_type, entity_id, entity_name, actor_id, project_id, created_at)
SELECT 'CREATED', 'PROJECT', (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), 'E-Commerce Platform',
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), NOW() - INTERVAL '5 days'
WHERE NOT EXISTS (SELECT 1 FROM activity_logs WHERE entity_name = 'E-Commerce Platform' AND action = 'CREATED');

INSERT INTO activity_logs (action, entity_type, entity_id, entity_name, actor_id, project_id, created_at)
SELECT 'CREATED', 'TASK', (SELECT id FROM tasks WHERE title = 'Implement shopping cart API'), 'Implement shopping cart API',
       (SELECT id FROM users WHERE email = 'alice@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), NOW() - INTERVAL '2 days'
WHERE NOT EXISTS (SELECT 1 FROM activity_logs WHERE entity_name = 'Implement shopping cart API' AND action = 'CREATED');

INSERT INTO activity_logs (action, entity_type, entity_id, entity_name, actor_id, project_id, created_at)
SELECT 'UPDATED', 'TASK', (SELECT id FROM tasks WHERE title = 'Implement shopping cart API'), 'Implement shopping cart API',
       (SELECT id FROM users WHERE email = 'bob@devcollab.io'),
       (SELECT id FROM projects WHERE name = 'E-Commerce Platform'), NOW() - INTERVAL '1 day'
WHERE NOT EXISTS (SELECT 1 FROM activity_logs WHERE entity_name = 'Implement shopping cart API' AND action = 'UPDATED');
