-- WealthLedger Portfolio API — seed data
-- 2 advisors, 5 clients, 8 accounts, 20 securities, 50 trades (+ a snapshot of positions).

-- ---- Advisors ----
INSERT INTO advisor (id, name, email) VALUES
    (1, 'Priya Sharma', 'priya.sharma@wealthledger.example'),
    (2, 'Marcus Chen',  'marcus.chen@wealthledger.example');

-- ---- Clients ----
INSERT INTO client (id, name, advisor_id, risk_profile) VALUES
    (1, 'Eleanor Whitfield', 1, 'CONSERVATIVE'),
    (2, 'Devon Okafor',      1, 'BALANCED'),
    (3, 'Harpreet Gill',     1, 'GROWTH'),
    (4, 'Sofia Russo',       2, 'BALANCED'),
    (5, 'James Thompson',    2, 'CONSERVATIVE');

-- ---- Accounts ----
INSERT INTO account (id, client_id, type, cash_balance) VALUES
    (1, 1, 'TFSA',    50000.0000),
    (2, 1, 'RRSP',   120000.0000),
    (3, 2, 'TFSA',    30000.0000),
    (4, 2, 'NON_REG', 80000.0000),
    (5, 3, 'RRSP',   150000.0000),
    (6, 4, 'TFSA',    45000.0000),
    (7, 4, 'NON_REG', 95000.0000),
    (8, 5, 'RRSP',    60000.0000);

-- ---- Securities (12 equity, 5 fixed income, 3 cash) ----
INSERT INTO security (symbol, name, asset_class, last_price, price_date) VALUES
    ('AAPL',  'Apple Inc.',                     'EQUITY',       231.5000, DATE '2026-12-15'),
    ('MSFT',  'Microsoft Corp.',                'EQUITY',       430.0000, DATE '2026-12-15'),
    ('GOOGL', 'Alphabet Inc.',                  'EQUITY',       178.2500, DATE '2026-12-15'),
    ('AMZN',  'Amazon.com Inc.',                'EQUITY',       205.1000, DATE '2026-12-15'),
    ('TSLA',  'Tesla Inc.',                     'EQUITY',       352.4000, DATE '2026-12-15'),
    ('NVDA',  'NVIDIA Corp.',                   'EQUITY',       138.9000, DATE '2026-12-15'),
    ('RY',    'Royal Bank of Canada',           'EQUITY',       172.3000, DATE '2026-12-15'),
    ('TD',    'Toronto-Dominion Bank',          'EQUITY',        78.1500, DATE '2026-12-15'),
    ('SHOP',  'Shopify Inc.',                   'EQUITY',       112.6000, DATE '2026-12-15'),
    ('BNS',   'Bank of Nova Scotia',            'EQUITY',        69.4000, DATE '2026-12-15'),
    ('ENB',   'Enbridge Inc.',                  'EQUITY',        59.8000, DATE '2026-12-15'),
    ('CNR',   'Canadian National Railway',      'EQUITY',       158.2000, DATE '2026-12-15'),
    ('XBB',   'iShares Core Cdn Bond ETF',      'FIXED_INCOME',  28.4000, DATE '2026-12-15'),
    ('ZAG',   'BMO Aggregate Bond ETF',         'FIXED_INCOME',  13.6000, DATE '2026-12-15'),
    ('VAB',   'Vanguard Cdn Aggregate Bond',    'FIXED_INCOME',  23.1000, DATE '2026-12-15'),
    ('LQD',   'iShares IG Corp Bond ETF',       'FIXED_INCOME', 108.7000, DATE '2026-12-15'),
    ('GOVT',  'iShares US Treasury Bond ETF',   'FIXED_INCOME',  22.9000, DATE '2026-12-15'),
    ('ZMMK',  'BMO Money Market Fund ETF',      'CASH',          50.0200, DATE '2026-12-15'),
    ('HISA',  'High Interest Savings ETF',      'CASH',          50.0100, DATE '2026-12-15'),
    ('CMR',   'iShares Premium Money Market',   'CASH',          50.0000, DATE '2026-12-15');

-- ---- Positions (snapshot of settled holdings) ----
INSERT INTO position (account_id, symbol, quantity, avg_cost) VALUES
    (1, 'XBB',  300.0000,  27.9000),
    (1, 'ZAG',  200.0000,  13.4000),
    (1, 'RY',    40.0000, 160.0000),
    (2, 'AAPL', 120.0000, 210.0000),
    (2, 'MSFT',  60.0000, 400.0000),
    (2, 'XBB',  500.0000,  28.0000),
    (2, 'CNR',   80.0000, 150.0000),
    (3, 'NVDA',  80.0000, 120.0000),
    (3, 'SHOP', 100.0000, 100.0000),
    (4, 'GOOGL', 90.0000, 170.0000),
    (4, 'AMZN',  60.0000, 195.0000),
    (4, 'ZAG',  300.0000,  13.5000),
    (5, 'TSLA',  50.0000, 300.0000),
    (5, 'NVDA', 150.0000, 110.0000),
    (5, 'AAPL',  90.0000, 205.0000),
    (6, 'VAB',  250.0000,  22.8000),
    (6, 'TD',   100.0000,  75.0000),
    (7, 'LQD',  120.0000, 105.0000),
    (7, 'BNS',  150.0000,  66.0000),
    (8, 'GOVT', 400.0000,  22.5000);

-- ---- Trades (50: a mix of SETTLED history, PENDING and a few REJECTED) ----
INSERT INTO trade (account_id, symbol, side, quantity, price, trade_date, status) VALUES
    (1, 'XBB',  'BUY',  300.0000,  27.9000, DATE '2026-09-02', 'SETTLED'),
    (1, 'ZAG',  'BUY',  200.0000,  13.4000, DATE '2026-09-03', 'SETTLED'),
    (1, 'RY',   'BUY',   40.0000, 160.0000, DATE '2026-09-10', 'SETTLED'),
    (2, 'AAPL', 'BUY',  120.0000, 210.0000, DATE '2026-08-15', 'SETTLED'),
    (2, 'MSFT', 'BUY',   60.0000, 400.0000, DATE '2026-08-16', 'SETTLED'),
    (2, 'XBB',  'BUY',  500.0000,  28.0000, DATE '2026-08-20', 'SETTLED'),
    (2, 'CNR',  'BUY',   80.0000, 150.0000, DATE '2026-09-01', 'SETTLED'),
    (3, 'NVDA', 'BUY',   80.0000, 120.0000, DATE '2026-07-11', 'SETTLED'),
    (3, 'SHOP', 'BUY',  100.0000, 100.0000, DATE '2026-07-12', 'SETTLED'),
    (4, 'GOOGL','BUY',   90.0000, 170.0000, DATE '2026-08-05', 'SETTLED'),
    (4, 'AMZN', 'BUY',   60.0000, 195.0000, DATE '2026-08-06', 'SETTLED'),
    (4, 'ZAG',  'BUY',  300.0000,  13.5000, DATE '2026-08-09', 'SETTLED'),
    (5, 'TSLA', 'BUY',   50.0000, 300.0000, DATE '2026-06-21', 'SETTLED'),
    (5, 'NVDA', 'BUY',  150.0000, 110.0000, DATE '2026-06-22', 'SETTLED'),
    (5, 'AAPL', 'BUY',   90.0000, 205.0000, DATE '2026-07-01', 'SETTLED'),
    (6, 'VAB',  'BUY',  250.0000,  22.8000, DATE '2026-09-14', 'SETTLED'),
    (6, 'TD',   'BUY',  100.0000,  75.0000, DATE '2026-09-15', 'SETTLED'),
    (7, 'LQD',  'BUY',  120.0000, 105.0000, DATE '2026-09-18', 'SETTLED'),
    (7, 'BNS',  'BUY',  150.0000,  66.0000, DATE '2026-09-19', 'SETTLED'),
    (8, 'GOVT', 'BUY',  400.0000,  22.5000, DATE '2026-09-25', 'SETTLED'),
    (2, 'AAPL', 'SELL',  20.0000, 228.0000, DATE '2026-10-05', 'SETTLED'),
    (5, 'NVDA', 'SELL',  30.0000, 135.0000, DATE '2026-10-06', 'SETTLED'),
    (3, 'SHOP', 'SELL',  25.0000, 110.0000, DATE '2026-10-09', 'SETTLED'),
    (4, 'GOOGL','SELL',  15.0000, 176.0000, DATE '2026-10-12', 'SETTLED'),
    (1, 'RY',   'BUY',   10.0000, 170.0000, DATE '2026-10-15', 'SETTLED'),
    (2, 'MSFT', 'BUY',   15.0000, 425.0000, DATE '2026-10-20', 'SETTLED'),
    (6, 'TD',   'BUY',   25.0000,  77.0000, DATE '2026-10-22', 'SETTLED'),
    (7, 'BNS',  'BUY',   50.0000,  68.0000, DATE '2026-10-25', 'SETTLED'),
    (8, 'GOVT', 'SELL',  50.0000,  22.8000, DATE '2026-10-28', 'SETTLED'),
    (3, 'NVDA', 'BUY',   20.0000, 130.0000, DATE '2026-11-02', 'SETTLED'),
    (5, 'AAPL', 'SELL',  10.0000, 230.0000, DATE '2026-11-05', 'SETTLED'),
    (4, 'AMZN', 'BUY',   20.0000, 200.0000, DATE '2026-11-08', 'SETTLED'),
    (1, 'ZAG',  'BUY',   50.0000,  13.5000, DATE '2026-11-10', 'SETTLED'),
    (2, 'CNR',  'SELL',  10.0000, 156.0000, DATE '2026-11-12', 'SETTLED'),
    (6, 'VAB',  'BUY',   40.0000,  23.0000, DATE '2026-11-15', 'SETTLED'),
    (1, 'AAPL', 'BUY',   30.0000, 231.0000, DATE '2026-12-01', 'PENDING'),
    (2, 'GOOGL','BUY',   40.0000, 178.0000, DATE '2026-12-02', 'PENDING'),
    (3, 'TSLA', 'BUY',   15.0000, 350.0000, DATE '2026-12-03', 'PENDING'),
    (4, 'NVDA', 'BUY',   60.0000, 139.0000, DATE '2026-12-04', 'PENDING'),
    (5, 'MSFT', 'BUY',   20.0000, 429.0000, DATE '2026-12-05', 'PENDING'),
    (6, 'ENB',  'BUY',  200.0000,  59.0000, DATE '2026-12-08', 'PENDING'),
    (7, 'SHOP', 'BUY',   80.0000, 112.0000, DATE '2026-12-09', 'PENDING'),
    (8, 'XBB',  'BUY',  300.0000,  28.3000, DATE '2026-12-10', 'PENDING'),
    (2, 'AAPL', 'SELL', 200.0000, 230.0000, DATE '2026-12-11', 'PENDING'),
    (3, 'SHOP', 'SELL',  40.0000, 112.0000, DATE '2026-12-11', 'PENDING'),
    (1, 'TSLA', 'BUY',   50.0000, 352.0000, DATE '2026-11-20', 'REJECTED'),
    (3, 'NVDA', 'SELL', 999.0000, 138.0000, DATE '2026-11-21', 'REJECTED'),
    (6, 'AAPL', 'BUY',  500.0000, 231.0000, DATE '2026-11-22', 'REJECTED'),
    (8, 'TSLA', 'SELL', 100.0000, 350.0000, DATE '2026-11-23', 'REJECTED'),
    (4, 'MSFT', 'BUY',  400.0000, 430.0000, DATE '2026-11-24', 'REJECTED');

-- Keep IDENTITY sequences ahead of the explicit ids we inserted.
SELECT setval(pg_get_serial_sequence('advisor', 'id'), (SELECT MAX(id) FROM advisor));
SELECT setval(pg_get_serial_sequence('client',  'id'), (SELECT MAX(id) FROM client));
SELECT setval(pg_get_serial_sequence('account', 'id'), (SELECT MAX(id) FROM account));
