-- SpendSense AI V2: Core Finance Schema (categories, expenses, expense_tags, incomes, budgets, budget_alerts)

CREATE TABLE categories (
    id          BIGSERIAL   PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name        VARCHAR(60) NOT NULL,
    color       VARCHAR(7)  NOT NULL DEFAULT '#0E7490',
    icon        VARCHAR(40) NOT NULL DEFAULT 'tag',
    is_default  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(255) NOT NULL DEFAULT 'system'
);

CREATE UNIQUE INDEX uq_categories_user_name_lower ON categories (user_id, LOWER(name));
CREATE INDEX idx_categories_user ON categories(user_id);

CREATE TABLE expenses (
    id           BIGSERIAL     PRIMARY KEY,
    user_id      BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id  BIGINT        NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    amount       DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    currency     VARCHAR(3)    NOT NULL DEFAULT 'INR',
    merchant     VARCHAR(120),
    note         TEXT,
    expense_date DATE          NOT NULL,
    source       VARCHAR(16)   NOT NULL DEFAULT 'MANUAL' CHECK (source IN ('MANUAL', 'AI_DRAFT')),
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by   VARCHAR(255)  NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_expenses_user_date ON expenses(user_id, expense_date DESC);
CREATE INDEX idx_expenses_user_cat_date ON expenses(user_id, category_id, expense_date);

CREATE TABLE expense_tags (
    expense_id BIGINT      NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
    tag        VARCHAR(40) NOT NULL,
    PRIMARY KEY (expense_id, tag)
);

CREATE TABLE incomes (
    id           BIGSERIAL     PRIMARY KEY,
    user_id      BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id  BIGINT        REFERENCES categories(id) ON DELETE RESTRICT,
    amount       DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    currency     VARCHAR(3)    NOT NULL DEFAULT 'INR',
    source_name  VARCHAR(120),
    note         TEXT,
    income_date  DATE          NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by   VARCHAR(255)  NOT NULL DEFAULT 'system'
);

CREATE INDEX idx_incomes_user_date ON incomes(user_id, income_date DESC);

CREATE TABLE budgets (
    id           BIGSERIAL     PRIMARY KEY,
    user_id      BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id  BIGINT        NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    period       CHAR(7)       NOT NULL,
    limit_amount DECIMAL(12,2) NOT NULL CHECK (limit_amount > 0),
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by   VARCHAR(255)  NOT NULL DEFAULT 'system',
    UNIQUE (user_id, category_id, period)
);

CREATE INDEX idx_budgets_user_period ON budgets(user_id, period);

CREATE TABLE budget_alerts (
    id            BIGSERIAL     PRIMARY KEY,
    budget_id     BIGINT        NOT NULL REFERENCES budgets(id) ON DELETE CASCADE,
    user_id       BIGINT        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    period        CHAR(7)       NOT NULL,
    threshold     VARCHAR(16)   NOT NULL CHECK (threshold IN ('WARN_80', 'EXCEEDED_100')),
    actual_amount DECIMAL(12,2) NOT NULL,
    limit_amount  DECIMAL(12,2) NOT NULL,
    triggered_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    acknowledged  BOOLEAN       NOT NULL DEFAULT FALSE,
    UNIQUE (budget_id, threshold)
);

CREATE INDEX idx_budget_alerts_user_period ON budget_alerts(user_id, period);
