/** GET /api/cars/ranges: the span of the published cars; all null when nothing is published. */
export interface CarRanges {
  minYear: number | null;
  maxYear: number | null;
  minMileage: number | null;
  maxMileage: number | null;
}

/** The list's range filters; a range left out does not filter. Both ends are included. */
export interface CarRangeFilter {
  years?: [number, number];
  mileages?: [number, number];
}
