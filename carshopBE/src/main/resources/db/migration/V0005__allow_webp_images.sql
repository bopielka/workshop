ALTER TABLE car_image DROP CONSTRAINT car_image_content_type_check;
ALTER TABLE car_image ADD CONSTRAINT car_image_content_type_check
  CHECK (content_type IN ('image/png', 'image/jpeg', 'image/webp'));
