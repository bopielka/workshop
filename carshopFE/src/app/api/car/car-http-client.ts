import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { CarDto } from '@/app/domain/dto/CarDto';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';
import { PaginatedResponse } from '@/app/domain/dto/PaginatedResponse';
import { CarRangeFilter, CarRanges } from '@/app/domain/dto/CarRanges';

const BASE = '/api/cars';

export const carImageUrl = (imageId: number): string => `${BASE}/images/${imageId}`;

const toCardDto = (car: CarDto): CarCardDto => ({
  id: car.id,
  model: car.model,
  make: car.make,
  yearOfProduction: car.yearOfProduction,
  mileage: car.mileage,
  price: car.price,
  isDraft: car.isDraft,
  mainImage: car.images.find((img) => img.isMain) ?? car.images[0],
});

@Injectable({ providedIn: 'root' })
export class CarHttpClient {
  private http = inject(HttpClient);

  async getCarsPage(
    page: number,
    size: number = 12,
    search: string = '',
    { years, mileages }: CarRangeFilter = {},
  ): Promise<PaginatedResponse<CarCardDto>> {
    const params: Record<string, string | number> = { page, size };
    if (search) params['search'] = search;
    if (years) [params['yearFrom'], params['yearTo']] = years;
    if (mileages) [params['mileageFrom'], params['mileageTo']] = mileages;
    const r = await firstValueFrom(this.http.get<PaginatedResponse<CarDto>>(BASE, { params }));
    return this.mapToCardDtoPage(r);
  }

  async getCarRanges(): Promise<CarRanges> {
    return firstValueFrom(this.http.get<CarRanges>(`${BASE}/ranges`));
  }

  async getCarsPageForManage(
    page: number,
    size: number = 12,
    search: string = '',
  ): Promise<PaginatedResponse<CarCardDto>> {
    const params: Record<string, string | number> = { page, size };
    if (search) params['search'] = search;
    const r = await firstValueFrom(
      this.http.get<PaginatedResponse<CarDto>>(`${BASE}/manage`, { params }),
    );
    return this.mapToCardDtoPage(r);
  }

  private mapToCardDtoPage(r: PaginatedResponse<CarDto>): PaginatedResponse<CarCardDto> {
    return { ...r, resources: r.resources.map(toCardDto) };
  }

  async getCarById(id: number): Promise<CarDto> {
    return firstValueFrom(this.http.get<CarDto>(`${BASE}/${id}`));
  }

  async createCar(car: Omit<CarDto, 'id' | 'images'>, images: File[]): Promise<CarDto> {
    const form = new FormData();
    form.append('car', new Blob([JSON.stringify(car)], { type: 'application/json' }));
    images.forEach((file) => form.append('images', file));
    return firstValueFrom(this.http.post<CarDto>(BASE, form));
  }

  /** The first photo is the main one: the first new one with newMainImage, else the first kept. */
  async updateCar(
    id: number,
    car: Omit<CarDto, 'id' | 'images'>,
    keepImageIds: number[],
    newImages: File[],
    newMainImage: boolean,
  ): Promise<CarDto> {
    const form = new FormData();
    form.append('car', new Blob([JSON.stringify(car)], { type: 'application/json' }));
    if (keepImageIds.length > 0) {
      form.append('keepImageIds', keepImageIds.join(','));
    }
    newImages.forEach((file) => form.append('newImages', file));
    form.append('newMainImage', String(newMainImage));
    return firstValueFrom(this.http.put<CarDto>(`${BASE}/${id}`, form));
  }

  /** Publishes a draft (false) or takes a listing back to drafts (true); nothing else changes. */
  async setDraft(id: number, isDraft: boolean): Promise<CarDto> {
    return firstValueFrom(this.http.put<CarDto>(`${BASE}/${id}/draft`, { isDraft }));
  }

  async deleteCar(id: number): Promise<void> {
    return firstValueFrom(this.http.delete<void>(`${BASE}/${id}`));
  }

  /** The promoted cars; without any, the five most expensive ones. */
  async getRecommendedCars(): Promise<CarCardDto[]> {
    const cars = await firstValueFrom(this.http.get<CarDto[]>(`${BASE}/recommended`));
    return cars.map(toCardDto);
  }
}
