-- Seed the current in-app profile titles and frames. Safe to re-run.
INSERT OR REPLACE INTO catalog_items
(id,catalog_type,name,category,price,sort_order,active,payload)
VALUES
('diamond_soul','title','Diamond Soul','Profile title',1000,0,1,'{"colorArgb":"0xFFB9E8FF","subtitle":"3 days · Profile title"}'),
('heart_keeper','title','Heart Keeper','Profile title',1000,1,1,'{"colorArgb":"0xFFFF9EC8","subtitle":"3 days · Profile title"}'),
('meowians','title','Meowians','Profile title',1000,2,1,'{"colorArgb":"0xFFD7B5FF","subtitle":"3 days · Profile title"}'),
('power_speaker','title','Power Speaker','Profile title',1000,3,1,'{"colorArgb":"0xFFFFD27D","subtitle":"3 days · Profile title"}'),
('royal_elite','title','Royal Elite','Profile title',1000,4,1,'{"colorArgb":"0xFFFFDFA0","subtitle":"3 days · Profile title"}'),
('star_voyager','title','Star Voyager','Profile title',1000,5,1,'{"colorArgb":"0xFFB8B8FF","subtitle":"3 days · Profile title"}'),
('vibe_icon','title','Vibe Icon','Profile title',1000,6,1,'{"colorArgb":"0xFFFFA8D1","subtitle":"3 days · Profile title"}'),
('voice_legend','title','Voice Legend','Profile title',1000,7,1,'{"colorArgb":"0xFF9CEBDB","subtitle":"3 days · Profile title"}'),
('newcomer_frame','frame','Newcomer','Profile frame',0,0,1,'{"colorArgb":"0xFF37B8A4","subtitle":"FREE · 7 days for every account"}'),
('purple_music','frame','Purple Music','Profile frame',1000,1,1,'{"colorArgb":"0xFF8B2BFF","subtitle":"Purple Music frame · 3 days"}'),
('new_year_2027','frame','New Year 2027','Profile frame',500000,2,1,'{"colorArgb":"0xFF87CEFA","subtitle":"Sky-blue glitter frame with a shining silver 2027 banner · 30 days"}');
