-- Source: supplied TLDC printed tariff and WhatsApp business profile.
-- No service turnaround promises were supplied. Abbreviations preserved.
-- Do not reprice historic order items. Existing sample services are deactivated.
UPDATE shop_settings SET address='C-368, New Ashok Nagar, Delhi 110096, India', hours='9:00 AM – 9:00 PM',version=version+1 WHERE id='shop' AND address='' AND hours='';
UPDATE services SET active=0,public_visible=0,version=version+1 WHERE id LIKE 'sample-%' AND active=1;
INSERT OR IGNORE INTO services (id,name,name_hi,category,garment_type,pricing_unit,rate_paise,turnaround_hours,description,active,public_visible,sort_order,version) VALUES
('tldc-shirt','Shirt','शर्ट','Male','','piece',9900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,10,1),
('tldc-trouser','Trouser','पैंट','Male','','piece',9900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,20,1),
('tldc-coat','Coat','कोट','Male','','piece',24900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,30,1),
('tldc-jacket-h','Jacket H','जैकेट H','Male','','piece',23900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,40,1),
('tldc-jacket-f','Jacket F','जैकेट F','Male','','piece',27000,0,'From supplied rate card. Turnaround unconfirmed.',1,1,50,1),
('tldc-sherwani','Sherwani','शेरवानी','Male','','piece',54900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,60,1),
('tldc-saree-n','Saree N','साड़ी N','Female','','piece',24900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,70,1),
('tldc-saree-h','Saree H','साड़ी H','Female','','piece',49900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,80,1),
('tldc-dress-n','Dress N','ड्रेस N','Female','','piece',24900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,90,1),
('tldc-dress-h','Dress H','ड्रेस H','Female','','piece',39900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,100,1),
('tldc-shawl','Shawl','शॉल','Female','','piece',19900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,110,1),
('tldc-pashmina','Pashmina','पश्मीना','Female','','piece',29900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,120,1),
('tldc-overcoat','Overcoat','ओवरकोट','Female','','piece',34900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,130,1),
('tldc-lehanga-n','Lehanga N','लहंगा N','Female','','piece',54900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,140,1),
('tldc-lehanga-h','Lehanga H','लहंगा H','Female','','piece',154900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,150,1),
('tldc-blanket','Blanket S/D','कंबल S/D','Household','','piece',34900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,160,1),
('tldc-pillow','Pillow S/H','तकिया S/H','Household','','piece',49900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,170,1),
('tldc-curtain-door-199','Curtain Door — ₹199 variant','दरवाज़े का पर्दा — ₹199','Household','','piece',19900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,180,1),
('tldc-curtain-door-279','Curtain Door — ₹279 variant','दरवाज़े का पर्दा — ₹279','Household','','piece',27900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,190,1),
('tldc-premium-laundry','Premium laundry','प्रीमियम लॉन्ड्री','Laundry','','kg',14900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,200,1),
('tldc-woollen-wash','Woollen wash','ऊनी कपड़ों की धुलाई','Laundry','','kg',14500,0,'From supplied rate card. Turnaround unconfirmed.',1,1,210,1),
('tldc-wash-fold','Wash & fold','धुलाई और फोल्ड','Laundry','','kg',7000,0,'From supplied rate card. Turnaround unconfirmed.',1,1,220,1),
('tldc-wash-iron','Wash & iron','धुलाई और प्रेस','Laundry','','kg',9900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,230,1),
('tldc-curtain-wash','Curtain wash','पर्दे की धुलाई','Laundry','','kg',14900,0,'From supplied rate card. Turnaround unconfirmed.',1,1,240,1),
('tldc-sofa-chair','Sofa / chair (per seat)','सोफ़ा / कुर्सी (प्रति सीट)','Other','','piece',29900,0,'₹299 per seat; enter number of seats as quantity. Turnaround unconfirmed.',1,1,250,1),
('tldc-shoes-spa','Shoes spa (quote)','जूते स्पा (दर पूछें)','Other','','flat',NULL,0,'Printed ₹259/SEAT; confirm billing unit and quote manually. Turnaround unconfirmed.',1,0,260,1);
UPDATE meta SET revision=revision+1 WHERE id=1;
