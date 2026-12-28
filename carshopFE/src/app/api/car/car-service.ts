import { inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import {
  injectInfiniteQuery,
  injectMutation,
  injectQuery,
  keepPreviousData,
  QueryClient,
} from '@tanstack/angular-query-experimental';
import { TranslateService } from '@ngx-translate/core';
import { NzMessageService } from 'ng-zorro-antd/message';
import { CarHttpClient } from './car-http-client';
import { CarDto } from '@/app/domain/dto/CarDto';
import { CarRangeFilter } from '@/app/domain/dto/CarRanges';

export const CAR_QUERY_KEY = 'cars';

/** The promoted cars; without any, the most expensive ones. */
export const injectRecommendedCarsQuery = () => {
  const api = inject(CarHttpClient);
  return injectQuery(() => ({
    queryKey: [CAR_QUERY_KEY, 'recommended'],
    queryFn: () => api.getRecommendedCars(),
  }));
};

/** The published cars, page after page (fetchNextPage) for a list that grows while scrolled. */
export const injectCarsInfiniteQuery = (
  size: number,
  search: () => string,
  ranges: () => CarRangeFilter,
) => {
  const api = inject(CarHttpClient);
  return injectInfiniteQuery(() => ({
    queryKey: [CAR_QUERY_KEY, 'list', size, search(), ranges()],
    queryFn: ({ pageParam }) => api.getCarsPage(pageParam, size, search(), ranges()),
    initialPageParam: 0,
    getNextPageParam: (last, pages) =>
      pages.length * size < last.totalRecordCount ? pages.length : undefined,
    // the cars found before stay until the new ones are there
    placeholderData: keepPreviousData,
  }));
};

/** The bounds of the list's range filters (published cars only). */
export const injectCarRangesQuery = () => {
  const api = inject(CarHttpClient);
  return injectQuery(() => ({
    queryKey: [CAR_QUERY_KEY, 'ranges'],
    queryFn: () => api.getCarRanges(),
  }));
};

export const injectCarsPageForManageQuery = (
  page: () => number,
  size: number = 12,
  search: () => string = () => '',
) => {
  const api = inject(CarHttpClient);
  return injectQuery(() => ({
    queryKey: [CAR_QUERY_KEY, 'manage', page(), size, search()],
    queryFn: () => api.getCarsPageForManage(page(), size, search()),
    // the previous page stays while the next one loads; without it the total drops to 0 meanwhile,
    // and nz-pagination "corrects" page 2 back to page 1
    placeholderData: keepPreviousData,
  }));
};

export const injectCarQuery = (id: () => number) => {
  const api = inject(CarHttpClient);
  return injectQuery(() => ({
    queryKey: [CAR_QUERY_KEY, id()],
    queryFn: () => api.getCarById(id()),
    enabled: !!id(),
  }));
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
