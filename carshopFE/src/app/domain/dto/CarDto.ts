import { FuelType } from '@/app/domain/types/FuelType';
import { GearboxType } from '@/app/domain/types/GearboxType';
import { BodyType } from '@/app/domain/types/BodyType';
import { CarImageDto } from '@/app/domain/dto/CarImageDto';

/** null: missing in a draft; a published listing has everything except, sometimes, doorCount */
export interface CarDto {
  id: number;
  model: string | null;
  make: string | null;
  yearOfProduction: number | null;
  mileage: number | null;
  fuelType: FuelType | null;
  power: number | null;
  capacity: number | null;
  /** null when it does not apply (a motorcycle, a quad) */
  doorCount: number | null;
  gearboxType: GearboxType | null;
  bodyType: BodyType | null;
  description: string | null;
  /** short facts worth pointing out, e.g. "heated seats" */
  highlights: string[];
  price: number | null;
  isDraft: boolean;
  /** shown among the recommended cars on the homepage */
  isPromoted: boolean;
  images: CarImageDto[];
}
