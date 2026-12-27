import { inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import {
  infiniteQueryOptions,
  injectInfiniteQuery,
  injectMutation,
  injectQuery,
  keepPreviousData,
  QueryClient,
  queryOptions,
} from '@tanstack/angular-query-experimental';
import { TranslateService } from '@ngx-translate/core';
import { NzMessageService } from 'ng-zorro-antd/message';
import { CarHttpClient } from './car-http-client';
import { CarDto } from '@/app/domain/dto/CarDto';
import { CarRangeFilter } from '@/app/domain/dto/CarRanges';

export const CAR_QUERY_KEY = 'cars';

/** How many cars a list loads at a time. */
export const CARS_PAGE_SIZE = 12;

// The options of the queries that a page's resolver runs before the page opens (page-resolvers.ts):
// the page itself then finds their results ready.

/** The published cars, page after page (fetchNextPage) for a list that grows while scrolled. */
export const carsOptions = (api: CarHttpClient, search = '', ranges: CarRangeFilter = {}) =>
  infiniteQueryOptions({
    queryKey: [CAR_QUERY_KEY, 'list', search, ranges],
    queryFn: ({ pageParam }) => api.getCarsPage(pageParam, CARS_PAGE_SIZE, search, ranges),
    initialPageParam: 0,
    getNextPageParam: (last, pages) =>
      pages.length * CARS_PAGE_SIZE < last.totalRecordCount ? pages.length : undefined,
  });

/** The bounds of the list's range filters (published cars only). */
export const carRangesOptions = (api: CarHttpClient) =>
  queryOptions({
    queryKey: [CAR_QUERY_KEY, 'ranges'],
    queryFn: () => api.getCarRanges(),
  });

export const carsForManageOptions = (api: CarHttpClient, page = 0, search = '') =>
  queryOptions({
    queryKey: [CAR_QUERY_KEY, 'manage', page, search],
    queryFn: () => api.getCarsPageForManage(page, CARS_PAGE_SIZE, search),
  });

export const carOptions = (api: CarHttpClient, id: number) =>
  queryOptions({
    queryKey: [CAR_QUERY_KEY, id],
    queryFn: () => api.getCarById(id),
  });

export const injectCarsInfiniteQuery = (search: () => string, ranges: () => CarRangeFilter) => {
  const api = inject(CarHttpClient);
  return injectInfiniteQuery(() => ({
    ...carsOptions(api, search(), ranges()),
    // the cars found before stay until the new ones are there
    placeholderData: keepPreviousData,
  }));
};

export const injectCarRangesQuery = () => {
  const api = inject(CarHttpClient);
  return injectQuery(() => carRangesOptions(api));
};

export const injectCarsPageForManageQuery = (page: () => number, search: () => string) => {
  const api = inject(CarHttpClient);
  return injectQuery(() => ({
    ...carsForManageOptions(api, page(), search()),
    // the previous page stays while the next one loads; without it the total drops to 0 meanwhile,
    // and nz-pagination "corrects" page 2 back to page 1
    placeholderData: keepPreviousData,
  }));
};

export const injectCarQuery = (id: () => number) => {
  const api = inject(CarHttpClient);
  return injectQuery(() => ({ ...carOptions(api, id()), enabled: !!id() }));
};

/** After a change everything about cars is read again. */
const injectRefreshCars = () => {
  const client = inject(QueryClient);
  return () => client.invalidateQueries({ queryKey: [CAR_QUERY_KEY] });
};

export const injectCreateCarMutation = () => {
  const api = inject(CarHttpClient);
  const refreshCars = injectRefreshCars();
  return injectMutation(() => ({
    mutationFn: ({ car, images }: { car: Omit<CarDto, 'id' | 'images'>; images: File[] }) =>
      api.createCar(car, images),
    onSuccess: refreshCars,
  }));
};

export const injectUpdateCarMutation = () => {
  const api = inject(CarHttpClient);
  const refreshCars = injectRefreshCars();
  return injectMutation(() => ({
    mutationFn: ({
      id,
      car,
      keepImageIds,
      newImages,
      newMainImage,
    }: {
      id: number;
      car: Omit<CarDto, 'id' | 'images'>;
      keepImageIds: number[];
      newImages: File[];
      newMainImage: boolean;
    }) => api.updateCar(id, car, keepImageIds, newImages, newMainImage),
    onSuccess: refreshCars,
  }));
};

export const injectSetDraftMutation = () => {
  const api = inject(CarHttpClient);
  const refreshCars = injectRefreshCars();
  const message = inject(NzMessageService);
  const translate = inject(TranslateService);
  return injectMutation(() => ({
    mutationFn: ({ id, isDraft }: { id: number; isDraft: boolean }) => api.setDraft(id, isDraft),
    onSuccess: refreshCars,
    // 400: a draft with missing data or photos cannot be published
    onError: (error: Error) => {
      const incomplete = error instanceof HttpErrorResponse && error.status === 400;
      message.error(translate.instant(incomplete ? 'listing_incomplete' : 'car_saved_error'));
    },
  }));
};

export const injectDeleteCarMutation = () => {
  const api = inject(CarHttpClient);
  const refreshCars = injectRefreshCars();
  const message = inject(NzMessageService);
  const translate = inject(TranslateService);
  return injectMutation(() => ({
    mutationFn: (id: number) => api.deleteCar(id),
    onSuccess: refreshCars,
    onError: () => {
      message.error(translate.instant('car_deleted_error'));
    },
  }));
};
