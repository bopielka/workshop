import { FuelType } from '@/app/domain/types/FuelType';
import { GearboxType } from '@/app/domain/types/GearboxType';
import { BodyType } from '@/app/domain/types/BodyType';
import { CarImageDto } from '@/app/domain/dto/CarImageDto';

export interface CarDto {
  id: number;
  model: string;
  make: string;
  yearOfProduction: number;
  mileage: number;
  fuelType: FuelType;
  power: number;
  capacity: number;
  /** null when it does not apply (a motorcycle, a quad) */
  doorCount: number | null;
  gearboxType: GearboxType;
  bodyType: BodyType;
  description: string;
  price: number;
  isDraft: boolean;
  images: CarImageDto[];
}
