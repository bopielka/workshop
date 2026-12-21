import { CarImageDto } from '@/app/domain/dto/CarImageDto';

/** null: missing in a draft */
export interface CarCardDto {
  id: number;
  model: string | null;
  make: string | null;
  yearOfProduction: number | null;
  mileage: number | null;
  price: number | null;
  isDraft: boolean;
  /** Missing in a draft without photos. */
  mainImage?: CarImageDto;
}
