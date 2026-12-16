import { CarImageDto } from '@/app/domain/dto/CarImageDto';

export interface CarCardDto {
  id: number;
  model: string;
  make: string;
  yearOfProduction: number;
  mileage: number;
  price: number;
  isDraft: boolean;
  /** Missing only for legacy cars saved without photos. */
  mainImage?: CarImageDto;
}
