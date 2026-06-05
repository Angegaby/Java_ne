-- PostgreSQL trigger: auto-create notification when a bill is inserted
CREATE OR REPLACE FUNCTION fn_create_bill_notification()
RETURNS TRIGGER AS $$
DECLARE
    customer_name VARCHAR(255);
    month_name VARCHAR(20);
BEGIN
    SELECT full_name INTO customer_name FROM customers WHERE id = NEW.customer_id;

    month_name := CASE NEW.billing_month
        WHEN 1 THEN 'January' WHEN 2 THEN 'February' WHEN 3 THEN 'March'
        WHEN 4 THEN 'April' WHEN 5 THEN 'May' WHEN 6 THEN 'June'
        WHEN 7 THEN 'July' WHEN 8 THEN 'August' WHEN 9 THEN 'September'
        WHEN 10 THEN 'October' WHEN 11 THEN 'November' WHEN 12 THEN 'December'
    END;

    INSERT INTO notifications (customer_id, bill_id, message, status, created_at)
    VALUES (
        NEW.customer_id,
        NEW.id,
        'Dear ' || customer_name || ',' || E'\n' ||
        'Your ' || month_name || '/' || NEW.billing_year || ' utility bill of ' ||
        NEW.total_amount || ' FRW has been successfully processed.',
        'PENDING',
        CURRENT_TIMESTAMP
    );

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_bill_notification
    AFTER INSERT ON bills
    FOR EACH ROW
    EXECUTE PROCEDURE fn_create_bill_notification();
