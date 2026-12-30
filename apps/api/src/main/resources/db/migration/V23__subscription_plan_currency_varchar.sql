ALTER TABLE subscription_plans
    ALTER COLUMN currency TYPE VARCHAR(10) USING trim(currency)::VARCHAR(10);
