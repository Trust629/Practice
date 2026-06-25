ALTER TABLE volatility_metrics
    ADD COLUMN IF NOT EXISTS return_standard_deviation NUMERIC(38, 18),
    ADD COLUMN IF NOT EXISTS daily_volatility NUMERIC(38, 18),
    ADD COLUMN IF NOT EXISTS weekly_volatility NUMERIC(38, 18),
    ADD COLUMN IF NOT EXISTS monthly_volatility NUMERIC(38, 18);

UPDATE volatility_metrics
SET return_standard_deviation = COALESCE(return_standard_deviation, volatility),
    daily_volatility = COALESCE(daily_volatility, volatility),
    weekly_volatility = COALESCE(weekly_volatility, volatility * 2.64575131),
    monthly_volatility = COALESCE(monthly_volatility, volatility * 5.47722558)
WHERE volatility IS NOT NULL;
