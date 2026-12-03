PRAGMA foreign_keys=ON;
CREATE TABLE meta (id INTEGER PRIMARY KEY CHECK(id=1), revision INTEGER NOT NULL DEFAULT 0);
INSERT INTO meta VALUES(1,0);
CREATE TABLE customers (id TEXT PRIMARY KEY, name TEXT NOT NULL, phone TEXT NOT NULL UNIQUE, alternate_phone TEXT NOT NULL DEFAULT '', address TEXT NOT NULL DEFAULT '', landmark TEXT NOT NULL DEFAULT '', care_notes TEXT NOT NULL DEFAULT '', created_at TEXT NOT NULL, updated_at TEXT NOT NULL, version INTEGER NOT NULL CHECK(version>=1));
CREATE TABLE services (id TEXT PRIMARY KEY, name TEXT NOT NULL, name_hi TEXT NOT NULL DEFAULT '', category TEXT NOT NULL, garment_type TEXT NOT NULL DEFAULT '', pricing_unit TEXT NOT NULL CHECK(pricing_unit IN ('piece','kg','set','flat')), rate_paise INTEGER CHECK(rate_paise>=0), turnaround_hours INTEGER NOT NULL CHECK(turnaround_hours>=0), description TEXT NOT NULL DEFAULT '', active INTEGER NOT NULL CHECK(active IN (0,1)), public_visible INTEGER NOT NULL CHECK(public_visible IN (0,1)), sort_order INTEGER NOT NULL DEFAULT 0, version INTEGER NOT NULL CHECK(version>=1));
CREATE TABLE orders (id TEXT PRIMARY KEY, order_number TEXT NOT NULL UNIQUE, customer_id TEXT NOT NULL REFERENCES customers(id), source TEXT NOT NULL CHECK(source IN ('phone','website','whatsapp','walk_in')), status TEXT NOT NULL CHECK(status IN ('booked','picked_up','in_process','ready','delivered','cancelled')), pickup_address TEXT NOT NULL, pickup_at TEXT, due_at TEXT, delivered_at TEXT, subtotal_paise INTEGER NOT NULL CHECK(subtotal_paise>=0), discount_paise INTEGER NOT NULL CHECK(discount_paise>=0 AND discount_paise<=subtotal_paise), delivery_fee_paise INTEGER NOT NULL CHECK(delivery_fee_paise>=0), total_paise INTEGER NOT NULL CHECK(total_paise=subtotal_paise-discount_paise+delivery_fee_paise), garment_count INTEGER NOT NULL CHECK(garment_count>=0), notes TEXT NOT NULL, priority TEXT NOT NULL CHECK(priority IN ('normal','urgent')), version INTEGER NOT NULL CHECK(version>=1), created_at TEXT NOT NULL, updated_at TEXT NOT NULL);
CREATE TABLE order_items (id TEXT PRIMARY KEY, order_id TEXT NOT NULL REFERENCES orders(id), service_id TEXT NOT NULL REFERENCES services(id), service_name TEXT NOT NULL, service_name_hi TEXT NOT NULL DEFAULT '', pricing_unit TEXT NOT NULL, quantity_milli INTEGER NOT NULL CHECK(quantity_milli>0), rate_paise INTEGER NOT NULL CHECK(rate_paise>=0), line_total_paise INTEGER NOT NULL CHECK(line_total_paise>=0), notes TEXT NOT NULL);
CREATE TABLE payments (id TEXT PRIMARY KEY, order_id TEXT NOT NULL REFERENCES orders(id), amount_paise INTEGER NOT NULL CHECK(amount_paise<>0), method TEXT NOT NULL CHECK(method IN ('cash','upi','other')), reference TEXT NOT NULL, paid_at TEXT NOT NULL, reversal_of TEXT UNIQUE REFERENCES payments(id), CHECK((amount_paise>0 AND reversal_of IS NULL) OR (amount_paise<0 AND reversal_of IS NOT NULL)));
CREATE TABLE status_history (id TEXT PRIMARY KEY, order_id TEXT NOT NULL REFERENCES orders(id), previous_status TEXT, status TEXT NOT NULL, timestamp TEXT NOT NULL);
CREATE TABLE shop_settings (id TEXT PRIMARY KEY CHECK(id='shop'), name TEXT NOT NULL, phone TEXT NOT NULL, address TEXT NOT NULL, hours TEXT NOT NULL, version INTEGER NOT NULL);
CREATE TABLE callback_requests (id TEXT PRIMARY KEY, name TEXT NOT NULL, phone TEXT NOT NULL, preferred_time TEXT, message TEXT NOT NULL DEFAULT '', consent INTEGER NOT NULL CHECK(consent IN(0,1)), status TEXT NOT NULL CHECK(status IN('new','contacted','closed')), created_at TEXT NOT NULL);
CREATE TABLE mutation_log (id TEXT PRIMARY KEY, hash TEXT NOT NULL, revision INTEGER NOT NULL, created_at TEXT NOT NULL);
CREATE TABLE mutation_guard (id TEXT PRIMARY KEY, ok INTEGER NOT NULL CHECK(ok=1));
CREATE INDEX orders_customer ON orders(customer_id,created_at);
CREATE INDEX orders_status ON orders(status,due_at);
CREATE INDEX items_order ON order_items(order_id);
CREATE INDEX payments_order ON payments(order_id);
CREATE INDEX history_order ON status_history(order_id);
INSERT INTO shop_settings VALUES('shop','The Loyal Dryclean','+919266835243','','',1);
INSERT INTO services VALUES
('sample-shirt','Shirt ironing','शर्ट प्रेस','Ironing','Shirt','piece',NULL,24,'Sample — set your actual rate',1,0,10,1),
('sample-suit','Suit dry cleaning','सूट ड्राई क्लीनिंग','Dry cleaning','Suit','set',NULL,72,'Sample — set your actual rate',1,0,20,1),
('sample-saree','Saree dry cleaning','साड़ी ड्राई क्लीनिंग','Dry cleaning','Saree','piece',NULL,72,'Sample — set your actual rate',1,0,30,1),
('sample-wash','Wash & fold','धुलाई और फोल्ड','Laundry','','kg',NULL,48,'Sample — set your actual rate',1,0,40,1),
('sample-trouser','Trouser ironing','पैंट प्रेस','Ironing','Trouser','piece',NULL,24,'Sample — set your actual rate',1,0,50,1);