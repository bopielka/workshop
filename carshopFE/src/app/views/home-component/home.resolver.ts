import { ResolveFn } from '@angular/router';
import { inject } from '@angular/core';
import { CarHttpClient } from '@/app/api/car/car-http-client';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';

/** null when they cannot be loaded: the page still opens, with the contact details. */
export const homeResolver: ResolveFn<CarCardDto[] | null> = () => {
  return inject(CarHttpClient)
    .getRecommendedCars()
    .catch(() => null);
};
