-- Mobile incremental sync journal. The web register keeps writing through the
-- existing mutation endpoint; that endpoint appends one journal row per changed
-- record inside the same D1 batch.
CREATE TABLE IF NOT EXISTS change_log (
  seq INTEGER PRIMARY KEY AUTOINCREMENT,
  revision INTEGER NOT NULL,
  table_name TEXT NOT NULL CHECK(table_name IN ('customers','services','orders','order_items','payments','status_history','shop_settings')),
  row_id TEXT NOT NULL,
  action TEXT NOT NULL CHECK(action IN ('upsert','delete'))
);
CREATE INDEX IF NOT EXISTS change_log_revision ON change_log(revision,seq);
CREATE INDEX IF NOT EXISTS change_log_row ON change_log(table_name,row_id);

-- Seed the journal for records already present when this migration is installed.
-- Revisions are already reflected in meta, so clients that bootstrap after the
-- migration start from change_seq and only receive later changes.
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'customers',id,'upsert' FROM customers
WHERE NOT EXISTS(SELECT 1 FROM change_log);
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'services',id,'upsert' FROM services
WHERE NOT EXISTS(SELECT 1 FROM change_log WHERE table_name='services');
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'orders',id,'upsert' FROM orders
WHERE NOT EXISTS(SELECT 1 FROM change_log WHERE table_name='orders');
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'order_items',id,'upsert' FROM order_items
WHERE NOT EXISTS(SELECT 1 FROM change_log WHERE table_name='order_items');
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'payments',id,'upsert' FROM payments
WHERE NOT EXISTS(SELECT 1 FROM change_log WHERE table_name='payments');
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'status_history',id,'upsert' FROM status_history
WHERE NOT EXISTS(SELECT 1 FROM change_log WHERE table_name='status_history');
INSERT INTO change_log(revision,table_name,row_id,action)
SELECT (SELECT revision FROM meta WHERE id=1),'shop_settings',id,'upsert' FROM shop_settings
WHERE NOT EXISTS(SELECT 1 FROM change_log WHERE table_name='shop_settings');
