-- Mirror the existing in-app charm progression thresholds into D1.
-- The app validates the complete ordered set and falls back to local defaults if incomplete.
INSERT OR REPLACE INTO catalog_items (id,catalog_type,name,category,price,sort_order,active,payload) VALUES
('charm_1','charm','Star 1','Charm level',0,0,1,'{"threshold":100000}'),
('charm_2','charm','Star 2','Charm level',0,1,1,'{"threshold":500000}'),
('charm_3','charm','Star 3','Charm level',0,2,1,'{"threshold":10000000}'),
('charm_4','charm','Star 4','Charm level',0,3,1,'{"threshold":50000000}'),
('charm_5','charm','Star 5','Charm level',0,4,1,'{"threshold":100000000}'),
('charm_6','charm','Star 6','Charm level',0,5,1,'{"threshold":150000000}'),
('charm_7','charm','Star 7','Charm level',0,6,1,'{"threshold":200000000}'),
('charm_8','charm','Diamond 1','Charm level',0,7,1,'{"threshold":250000000}'),
('charm_9','charm','Diamond 2','Charm level',0,8,1,'{"threshold":300000000}'),
('charm_10','charm','Diamond 3','Charm level',0,9,1,'{"threshold":400000000}'),
('charm_11','charm','Diamond 4','Charm level',0,10,1,'{"threshold":500000000}'),
('charm_12','charm','Diamond 5','Charm level',0,11,1,'{"threshold":600000000}'),
('charm_13','charm','Diamond 6','Charm level',0,12,1,'{"threshold":800000000}'),
('charm_14','charm','Diamond 7','Charm level',0,13,1,'{"threshold":1000000000}'),
('charm_15','charm','Crown 1','Charm level',0,14,1,'{"threshold":1200000000}'),
('charm_16','charm','Crown 2','Charm level',0,15,1,'{"threshold":1600000000}'),
('charm_17','charm','Crown 3','Charm level',0,16,1,'{"threshold":2000000000}'),
('charm_18','charm','Crown 4','Charm level',0,17,1,'{"threshold":2500000000}'),
('charm_19','charm','Crown 5','Charm level',0,18,1,'{"threshold":3000000000}'),
('charm_20','charm','Divine 1','Charm level',0,19,1,'{"threshold":4000000000}'),
('charm_21','charm','Divine 2','Charm level',0,20,1,'{"threshold":5000000000}');
