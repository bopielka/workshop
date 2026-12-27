import { inject } from '@angular/core';
import { RedirectCommand, ResolveFn, Router } from '@angular/router';
import { QueryClient } from '@tanstack/angular-query-experimental';
import { CarHttpClient, carImageUrl } from '@/app/api/car/car-http-client';
import {
  carOptions,
  carRangesOptions,
  carsForManageOptions,
  carsOptions,
} from '@/app/api/car/car-service';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';

// A page opens once its cars and their photos are there. Cars seen before are taken as they are
// (staleTime: 'static'); the page refreshes them itself.

/** The longest wait for the photos: one that hangs does not keep the page closed. */
const PHOTOS_TIMEOUT = 10_000;

const loadPhotos = async (imageIds: number[]): Promise<void> => {
  const photos = imageIds.map(
    (id) =>
      new Promise<void>((done) => {
        const photo = new Image();
        photo.onload = photo.onerror = () => done();
        photo.src = carImageUrl(id);
      }),
  );
  await Promise.race([
    Promise.all(photos),
    new Promise((done) => setTimeout(done, PHOTOS_TIMEOUT)),
  ]);
};

const mainPhotos = (cars: CarCardDto[]): number[] =>
  cars.flatMap((car) => (car.mainImage ? [car.mainImage.id] : []));

/** The recommended cars; null when they cannot be loaded: the page still opens. */
export const homeResolver: ResolveFn<CarCardDto[] | null> = async () => {
  const api = inject(CarHttpClient);
  const client = inject(QueryClient);
  // no retries here: after a failure the page opens and its list tries again
  const once = { staleTime: 'static', retry: false } as const;
  const [recommended, list] = await Promise.all([
    api.getRecommendedCars().catch(() => null),
    client.infiniteQuery({ ...carsOptions(api), ...once }).catch(() => null),
    client.query({ ...carRangesOptions(api), ...once }).catch(() => null),
  ]);
  await loadPhotos(mainPhotos([...(recommended ?? []), ...(list?.pages[0].resources ?? [])]));
  return recommended;
};

/** Leads home from e.g. a 404: a missing car, or a draft opened by someone who is not a manager. */
export const carResolver: ResolveFn<boolean> = async (route) => {
  const api = inject(CarHttpClient);
  const client = inject(QueryClient);
  const home = new RedirectCommand(inject(Router).parseUrl('/'));
  const id = Number(route.paramMap.get('id'));
  if (!id) return home;
  try {
    const car = await client.query({ ...carOptions(api, id), staleTime: 'static' });
    await loadPhotos(car.images.map((image) => image.id));
    return true;
  } catch {
    return home;
  }
};

export const manageCarsResolver: ResolveFn<boolean> = async () => {
  const cars = await inject(QueryClient)
    .query({
      ...carsForManageOptions(inject(CarHttpClient)),
      staleTime: 'static',
      retry: false,
    })
    .catch(() => null);
  await loadPhotos(mainPhotos(cars?.resources ?? []));
  return true;
};
