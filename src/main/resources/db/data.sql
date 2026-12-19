-- Reference test data: fixed customers that scenarios can use. Scenarios that need their own data insert it themselves.
MERGE INTO customer (username, first_name, last_name, postal_code) KEY (username) VALUES
    ('standard_customer', 'Sam', 'Standard', '1011 AB'),
    ('business_customer', 'Bea', 'Business', '3011 CD'),
    ('abroad_customer', 'Abe', 'Abroad', '10115');
