import { NzUploadFile } from 'ng-zorro-antd/upload';
import { carImageUrl } from '@/app/api/car/car-http-client';
import { CarDto } from '@/app/domain/dto/CarDto';

/** A car's saved photos as the carousel and the form show them, the main one first. */
export const carPhotos = (car: CarDto): NzUploadFile[] =>
  [...car.images]
    .sort((a, b) => Number(b.isMain) - Number(a.isMain))
    .map((image) => ({ uid: String(image.id), name: image.filename, url: carImageUrl(image.id) }));

export const mainPhotoUid = (car: CarDto): string | null => {
  const main = car.images.find((image) => image.isMain);
  return main ? String(main.id) : null;
};
